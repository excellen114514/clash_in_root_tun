package com.roottun.clash.core

import org.yaml.snakeyaml.DumperOptions.FlowStyle
import org.yaml.snakeyaml.LoaderOptions
import org.yaml.snakeyaml.Yaml
import org.yaml.snakeyaml.error.MarkedYAMLException
import org.yaml.snakeyaml.error.YAMLException
import org.yaml.snakeyaml.nodes.MappingNode
import org.yaml.snakeyaml.nodes.Node
import org.yaml.snakeyaml.nodes.ScalarNode
import org.yaml.snakeyaml.nodes.SequenceNode
import org.yaml.snakeyaml.nodes.Tag
import java.util.Collections
import java.util.IdentityHashMap

/**
 * 用 YAML 节点的源位置编辑原文，不重新序列化订阅凭据或规则。
 *
 * 订阅可以使用 mihomo（go-yaml）支持的 YAML 锚点、别名与合并键 `<<`，本类在读取阶段按
 * YAML 1.1 合并语义把它们解析成「有效键值」用于校验与节点统计，但输出仍然保留原始文本，
 * 交给内核自行解析。
 */
object ClashYaml {
    private val KEY = Regex("[A-Za-z0-9_][A-Za-z0-9_.-]*")
    private val MARKERS = setOf("proxies", "proxy-groups", "proxy-providers", "rules", "rule-providers", "dns", "tun", "port", "mixed-port")
    private const val MAX_ALIASES = 200
    private const val MAX_DEPTH = 64
    val MANAGED_KEYS = setOf(
        "mixed-port", "port", "socks-port", "redir-port", "tproxy-port", "listeners", "tunnels", "ss-config", "vmess-config", "lan-allowed-ips", "lan-disallowed-ips",
        "external-controller", "external-ui", "secret", "allow-lan", "mode", "log-level",
        "external-controller-unix", "external-controller-pipe", "external-controller-tls",
        "ipv6", "tun", "dns", "profile", "unified-delay", "tcp-concurrent",
        "geodata-mode", "geodata-loader", "geo-auto-update", "geo-auto-update-interval",
        "find-process-mode", "routing-mark", "interface-name", "bind-address",
        "global-client-fingerprint", "keep-alive-interval", "keep-alive-idle",
        "disable-keep-alive", "udp", "hosts", "use-hosts", "use-system-hosts",
    )

    data class Section(val key: String?, val startLine: Int, val lines: List<String>)
    internal data class Entry(val name: String, val type: String?)

    internal class Document(val fields: Map<String, Node>, val sections: List<Section>) {
        private fun sequence(key: String): SequenceNode? = fields[key]?.let {
            it as? SequenceNode ?: error("订阅的 $key 必须是 YAML 列表；拒绝覆盖原有内容")
        }

        fun entries(key: String): List<Entry> = sequence(key)?.value.orEmpty().map { item ->
            val map = item as? MappingNode ?: error("订阅的 $key 列表项必须是映射")
            val values = effectiveValues(map)
            val name = values["name"] as? ScalarNode ?: error("订阅的 $key 列表项缺少 name")
            require(name.value.isNotBlank() && name.value.none(Char::isISOControl)) { "订阅节点或组名称为空或含控制字符" }
            Entry(name.value, (values["type"] as? ScalarNode)?.value)
        }

        fun body(removed: Set<String>, prefix: List<String> = emptyList()): String {
            val rules = if (prefix.isEmpty()) null else sequence("rules")
            if (rules != null) require(rules.value.all { it is ScalarNode && it.tag == Tag.STR }) {
                "订阅的 rules 含非字符串规则，无法保留原语义"
            }
            // 内置自检配置也可能由启动流程再次组装；已经相同的前缀无需插入两次。
            val insert = rules != null && rules.value.take(prefix.size).map { (it as ScalarNode).value } != prefix
            return buildString {
                sections.filterNot { it.key in removed }.forEach { section ->
                    section.lines.forEachIndexed { i, line ->
                        if (insert && rules != null && section.key == "rules" && section.startLine + i == rules.startMark.line) {
                            val col = line.offsetByCodePoints(0, rules.startMark.column)
                            if (rules.flowStyle == FlowStyle.FLOW) {
                                require(line.getOrNull(col) == '[') { "无法定位 rules 的行内列表，未修改订阅" }
                                append(line.take(col + 1))
                                append(prefix.joinToString(", ") { YamlWrite.quote(it) })
                                if (rules.value.isNotEmpty()) append(", ")
                                appendLine(line.drop(col + 1))
                            } else {
                                require(line.take(col).isBlank() && line.getOrNull(col) == '-') { "无法定位 rules 的首条规则，未修改订阅" }
                                prefix.forEach { appendLine("${line.take(col)}- ${YamlWrite.quote(it)}") }
                                appendLine(line)
                            }
                        } else appendLine(line)
                    }
                }
            }
        }
    }

    internal fun parse(text: String): Document {
        val source = text.removePrefix("\uFEFF").replace("\r\n", "\n").replace('\r', '\n')
        val lines = source.lines()
        require(lines.none { it.startsWith('%') || it.matches(Regex("(?:---|\\.\\.\\.)(?:\\s.*)?")) }) {
            "暂不支持 YAML 指令或文档分隔符；请使用单个块映射文档"
        }
        // compose 仅读取节点，不构造任何由订阅指定的 Java 类型。
        val root = try {
            // 只为读取节点树，别名不会被展开复制；限制数量避免恶意的别名炸弹拖慢解析，
            // 同时允许真实订阅使用锚点/别名（mihomo 同样支持）。
            Yaml(LoaderOptions().apply { maxAliasesForCollections = MAX_ALIASES; nestingDepthLimit = 48 })
                .compose(source.reader())
        } catch (e: YAMLException) {
            val line = (e as? MarkedYAMLException)?.problemMark?.line?.plus(1)
            error("订阅 YAML 语法或复杂度不受支持${line?.let { "（第 $it 行）" }.orEmpty()}；未应用分流")
        }
        require(root is MappingNode && root.flowStyle == FlowStyle.BLOCK) { "订阅顶层必须是单个块映射，不能安全编辑此写法" }
        validate(root)
        val starts = mutableListOf<Pair<String?, Int>>()
        // 顶层字段使用「合并后的有效键值」：合并键提供但没有显式写出的键同样可见。
        val fields = effectiveValues(root)
        root.value.forEach { pair ->
            val key = pair.keyNode as? ScalarNode ?: error("不支持复合 YAML 键")
            // 顶层合并键不单独成段：它的原文留在所在段落里，由内核按同样语义解析。
            if (isMergeKey(key)) return@forEach
            val row = key.startMark.line
            require(key.startMark.column == 0 && KEY.matches(key.value) &&
                (lines[row].startsWith("${key.value}:") || lines[row].startsWith("\"${key.value}\":") || lines[row].startsWith("'${key.value}':"))) {
                "第 ${row + 1} 行使用不支持的顶层键写法，无法安全编辑订阅"
            }
            if (starts.isEmpty() && row > 0) starts += null to 0
            starts += key.value to row
        }
        val sections = starts.mapIndexed { i, (key, row) -> Section(key, row, lines.subList(row, starts.getOrNull(i + 1)?.second ?: lines.size)) }
        return Document(fields, sections)
    }

    /** 是否是 YAML 合并键 `<<`（标签或原始标量值任一匹配）。 */
    private fun isMergeKey(node: Node): Boolean =
        node is ScalarNode && (node.tag == Tag.MERGE || node.value == "<<")

    /**
     * 解析映射节点的有效键值，支持 YAML 合并键 `<<`：
     * - 值可以是映射、指向映射的别名（compose 已解析为同一节点）或映射列表；
     * - 显式写出的键优先于合并结果；
     * - 多个合并源按出现顺序，靠前的优先（YAML 1.1 合并语义）。
     */
    internal fun effectiveValues(mapping: MappingNode, depth: Int = 0): Map<String, Node> {
        require(depth <= MAX_DEPTH) { "订阅 YAML 的合并键嵌套层数过深" }
        val values = LinkedHashMap<String, Node>()
        mapping.value.forEach { pair ->
            if (isMergeKey(pair.keyNode)) collectMerged(pair.valueNode, values, depth)
        }
        mapping.value.forEach { pair ->
            val key = pair.keyNode as? ScalarNode ?: error("不支持复合 YAML 键")
            if (!isMergeKey(key)) values[key.value] = pair.valueNode
        }
        return values
    }

    private fun collectMerged(node: Node, out: MutableMap<String, Node>, depth: Int) {
        when (node) {
            is MappingNode -> effectiveValues(node, depth + 1).forEach { (key, value) ->
                if (key !in out) out[key] = value
            }
            is SequenceNode -> node.value.forEach { item ->
                require(item is MappingNode) { "合并键 '<<' 的映射列表只能包含映射" }
                effectiveValues(item, depth + 1).forEach { (key, value) ->
                    if (key !in out) out[key] = value
                }
            }
            else -> error("合并键 '<<' 的值必须是映射或映射列表")
        }
    }

    private fun validate(root: Node) {
        // 别名在 compose 阶段已被解析为指向同一节点的引用，用身份集合防止自引用导致死循环。
        val visited = Collections.newSetFromMap(IdentityHashMap<Node, Boolean>())
        fun walk(node: Node, depth: Int) {
            require(depth <= MAX_DEPTH) { "订阅 YAML 的嵌套或引用层数过深" }
            if (!visited.add(node)) return
            when (node) {
                is MappingNode -> {
                    val seen = mutableSetOf<String>()
                    node.value.forEach { pair ->
                        val key = pair.keyNode as? ScalarNode ?: error("不支持复合 YAML 键")
                        if (isMergeKey(key)) {
                            checkMergeValue(pair.valueNode)
                        } else {
                            require(seen.add(key.value)) { "订阅 YAML 第 ${key.startMark.line + 1} 行有重复键" }
                            walk(key, depth + 1)
                        }
                        walk(pair.valueNode, depth + 1)
                    }
                }
                is SequenceNode -> node.value.forEach { walk(it, depth + 1) }
            }
        }
        walk(root, 0)
    }

    private fun checkMergeValue(node: Node) {
        when (node) {
            is MappingNode -> Unit
            is SequenceNode -> node.value.forEach { item ->
                require(item is MappingNode) { "合并键 '<<' 的映射列表只能包含映射" }
                checkMergeValue(item)
            }
            else -> error("合并键 '<<' 的值必须是映射或映射列表")
        }
    }

    // 格式探测也用于非 YAML 的分享链接，不能在这里把普通链接当成解析错误。
    fun topLevelKeys(text: String): List<String> = text.lineSequence().mapNotNull { line ->
        line.substringBefore(':', "").removeSurrounding("\"").removeSurrounding("'").takeIf(KEY::matches)
    }.toList()
    fun isClashConfig(text: String): Boolean = topLevelKeys(text).any { it in MARKERS }
    fun hasKey(text: String, key: String): Boolean = key in topLevelKeys(text)
    fun extractProxyNames(text: String): List<String> = parse(text).entries("proxies").map { it.name }
    fun sections(text: String): List<Section> = parse(text).sections
    fun stripKeys(text: String, removed: Set<String>): String = parse(text).body(removed)
}
