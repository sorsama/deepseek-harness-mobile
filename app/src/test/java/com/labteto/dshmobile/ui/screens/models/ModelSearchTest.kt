package com.labteto.dshmobile.ui.screens.models

import com.labteto.dshmobile.core.wire.dto.ModelCatalogModel
import com.labteto.dshmobile.core.wire.dto.ModelProviderGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelSearchTest {
    private val flash = ModelCatalogModel("flash-v4", "Fast")
    private val pro = ModelCatalogModel("pro-v4", "Pro")
    private val direct = ModelProviderGroup("deepseek-official", "DeepSeek", listOf(flash, pro))
    private val gateway = ModelProviderGroup("proxy", "Local gateway", listOf(flash))
    private val groups = listOf(direct, ModelProviderGroup("empty", "Empty"), gateway)

    @Test fun blankSearchKeepsProviderAndModelOrderAndOmitsEmptyGroups() {
        assertEquals(listOf(direct, gateway), groups.matchingModels("  "))
    }

    @Test fun providerAndModelCanMatchSeparateWordsInAnyOrder() {
        assertEquals(listOf(direct.copy(models = listOf(pro))), groups.matchingModels("  PRO    official "))
        assertEquals(listOf(gateway), groups.matchingModels("LOCAL fast"))
        assertTrue(groups.matchingModels("proxy pro-v4").isEmpty())
    }

    @Test fun identicalIdsStayUnderTheirOwnProvider() {
        assertEquals(listOf(direct.copy(models = listOf(flash)), gateway), groups.matchingModels("Flash-v4"))
    }

    @Test fun providerMonogramsStayCompactAndRecognizable() {
        assertEquals("DS", providerMonogram("DeepSeek", "deepseek-official"))
        assertEquals("OA", providerMonogram("OpenAI", "openai"))
        assertEquals("OR", providerMonogram("OpenRouter", "openrouter"))
        assertEquals("AB", providerMonogram("Amazon Bedrock", "amazon-bedrock"))
        assertEquals("AN", providerMonogram("Anthropic", "anthropic"))
        assertEquals("XA", providerMonogram("xAI", "xai"))
        assertEquals("MG", providerMonogram("", "my-gateway"))
        assertEquals("本", providerMonogram("本地代理", "local-cn"))
        assertEquals("?", providerMonogram("   ", ""))
    }
}
