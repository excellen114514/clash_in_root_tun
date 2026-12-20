package com.roottun.clash.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClashYamlMergeTest {

    /** 与真实订阅一致：`rule-providers` 里用内联映射作为合并键 `<<` 的值。 */
    private val inlineMergeYaml = """
        mixed-port: 7890
        rule-providers:
          apple-cn:
            <<:
              behavior: domain
              format: mrs
              interval: 86400
              path: ./ruleset/private.mrs
              type: http
              url: https://example.com/private.mrs
            path: ./ruleset/apple-cn.mrs
            url: https://example.com/apple-cn.mrs
        proxies:
          - <<:
              type: ss
              server: example.com
              cipher: aes-128-gcm
            name: node-1
            port: 443
            password: secret
        proxy-groups:
          - name: PROXY
            type: select
            proxies:
              - node-1
              - DIRECT
        rules:
          - MATCH,PROXY
    """.trimIndent()

    private val anchorMergeYaml = """
        x-base: &base
          type: vmess
          server: example.net
          port: 443
        proxies:
          - <<: *base
            name: n1
          - <<: *base
            name: n2
            port: 8443
        rules:
          - MATCH,DIRECT
    """.trimIndent()

    @Test
    fun inlineMergeMappingIsAccepted() {
        val doc = ClashYaml.parse(inlineMergeYaml)
        val proxies = doc.entries("proxies")
        assertEquals(1, proxies.size)
        assertEquals("node-1", proxies[0].name)
        // type 来自合并键提供的映射。
        assertEquals("ss", proxies[0].type)
        assertEquals(listOf("node-1"), ClashYaml.extractProxyNames(inlineMergeYaml))
        // 顶层字段仍然是显式键；合并键所在段落原样保留。
        assertTrue("rule-providers" in doc.fields)
        val body = doc.body(ClashYaml.MANAGED_KEYS, emptyList())
        assertTrue(body.contains("<<:"))
        assertTrue(body.contains("behavior: domain"))
    }

    @Test
    fun anchorsAndAliasesAreAccepted() {
        val doc = ClashYaml.parse(anchorMergeYaml)
        val proxies = doc.entries("proxies")
        assertEquals(listOf("n1", "n2"), proxies.map { it.name })
        assertEquals(listOf("vmess", "vmess"), proxies.map { it.type })
        // 显式键覆盖合并结果（n2 的 port 来自显式键，这里只验证合并与覆盖不抛异常且字段齐全）。
        assertEquals(listOf("n1", "n2"), ClashYaml.extractProxyNames(anchorMergeYaml))
    }

    @Test
    fun subscriptionParserAndComposerAcceptMergeYaml() {
        val parsed = SubscriptionParser.parse(inlineMergeYaml)
        assertTrue(parsed is ParsedSubscription.ClashYaml)
        parsed as ParsedSubscription.ClashYaml
        assertEquals(1, parsed.nodeCount)

        val composition = ConfigComposer.compose(inlineMergeYaml, RuntimeOptions())
        assertEquals(1, composition.nodeCount)
        assertTrue(composition.yaml.contains("<<:"))
        assertTrue(composition.yaml.contains("mixed-port: 0"))
        assertTrue(composition.yaml.contains("tun:"))
        assertTrue(composition.yaml.contains("rules:"))
    }

    @Test
    fun duplicateExplicitKeysAreStillRejected() {
        val duplicate = "proxies: []\nproxies: []\nrules:\n  - MATCH,DIRECT\n"
        val error = runCatching { ClashYaml.parse(duplicate) }.exceptionOrNull()
        assertTrue(error?.message.orEmpty().contains("重复键"))
    }

    @Test
    fun nonMappingMergeValueIsRejected() {
        val bad = "rule-providers:\n  a:\n    <<: 5\nrules:\n  - MATCH,DIRECT\n"
        val error = runCatching { ClashYaml.parse(bad) }.exceptionOrNull()
        assertTrue(error?.message.orEmpty().contains("合并键"))
    }
}
