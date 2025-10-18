/*
 * Copyright 2024-2025 Embabel Software, Inc.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.example.travel.agent

import com.embabel.agent.core.AgentPlatform
import com.embabel.tripper.TripperApplication
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@SpringBootTest(
    classes = [TripperApplication::class],
    properties = ["spring.profiles.active=test"]
)
class TripperAgentIntegrationTest {

    @Autowired
    lateinit var agentPlatform: AgentPlatform

    @Test
    fun `agent platform should discover TripperAgent`() {
        val agents = agentPlatform.agents()
        println("Discovered agents: ${agents.map { it.name }}")
        
        val tripperAgent = agents.find { it.name.contains("Tripper", ignoreCase = true) }
        assertNotNull(tripperAgent, "TripperAgent should be discovered by the platform")
        
        val actions = tripperAgent.actions
        assertTrue(actions.isNotEmpty(), "TripperAgent should have actions")
        println("TripperAgent has ${actions.size} actions: ${actions.map { it.name }}")
    }

    @Test
    fun `TripperAgent should be a Spring bean`() {
        val beans = agentPlatform.agents()
        assertTrue(beans.any { it.name.contains("Tripper", ignoreCase = true) },
            "TripperAgent should be registered as a Spring bean")
    }
}
