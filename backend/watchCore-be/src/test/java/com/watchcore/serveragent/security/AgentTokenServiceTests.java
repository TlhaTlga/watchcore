package com.watchcore.serveragent.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AgentTokenServiceTests {

    private final AgentTokenService tokenService =
            new AgentTokenService();

    @Test
    void generatesUniquePrefixedTokens() {
        String firstToken = tokenService.generateToken();
        String secondToken = tokenService.generateToken();

        assertTrue(firstToken.startsWith("wc_agent_"));
        assertTrue(secondToken.startsWith("wc_agent_"));
        assertNotEquals(firstToken, secondToken);
    }

    @Test
    void hashesTokenWithoutKeepingPlainText() {
        String hash = tokenService.hash("wc_agent_secret");

        assertEquals(64, hash.length());
        assertNotEquals("wc_agent_secret", hash);
        assertEquals(hash, tokenService.hash("wc_agent_secret"));
    }
}
