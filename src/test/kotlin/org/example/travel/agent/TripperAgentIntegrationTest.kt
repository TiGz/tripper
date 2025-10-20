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
import org.springframework.context.ApplicationContext
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@SpringBootTest(
    classes = [TripperApplication::class],
    properties = ["spring.profiles.active=test"]
)
class TripperAgentIntegrationTest {

    @Autowired
    lateinit var agentPlatform: AgentPlatform
    
    @Autowired
    lateinit var applicationContext: ApplicationContext

    @Test
    fun `agent platform should discover OtherTripperAgent but NOT TripperAgent`() {
        val agents = agentPlatform.agents()
        println("Discovered agents: ${agents.map { it.name }}")
        
        // OtherTripperAgent (in com.embabel.agent package) should be discovered
        val otherTripperAgent = agents.find { it.name.contains("OtherTripper", ignoreCase = true) }
        assertNotNull(otherTripperAgent, "OtherTripperAgent (in com.embabel.agent package) should be discovered by the platform")
        
        val actions = otherTripperAgent.actions
        assertTrue(actions.isNotEmpty(), "OtherTripperAgent should have actions")
        println("OtherTripperAgent has ${actions.size} actions: ${actions.map { it.name }}")
        
        // TripperAgent (in org.example.travel.agent package) should NOT be discovered
        val tripperAgent = agents.find { it.name.contains("Tripper", ignoreCase = true) && !it.name.contains("Other", ignoreCase = true) }
        assertNull(tripperAgent, "TripperAgent (in org.example.travel.agent package) should NOT be discovered - this demonstrates the bug")
    }

    @Test
    fun `OtherTripperAgent should be a Spring bean but TripperAgent should also be a bean`() {
        // Both agents should be Spring beans (component scanning works)
        val otherTripperAgentBeans = applicationContext.getBeansOfType(com.embabel.agent.OtherTripperAgent::class.java)
        assertTrue(otherTripperAgentBeans.isNotEmpty(), 
            "OtherTripperAgent should be registered as a Spring bean")
        assertEquals(1, otherTripperAgentBeans.size, 
            "Expected exactly one OtherTripperAgent bean")
        
        val tripperAgentBeans = applicationContext.getBeansOfType(TripperAgent::class.java)
        assertTrue(tripperAgentBeans.isNotEmpty(), 
            "TripperAgent should be registered as a Spring bean (component scanning works)")
        assertEquals(1, tripperAgentBeans.size, 
            "Expected exactly one TripperAgent bean")
        
        println("✅ Both agents are Spring beans (component scanning works)")
        println("❌ But only OtherTripperAgent is discovered by AgentPlatform (hardcoded package scanning)")
    }
    
    @Test
    fun `debug - check what beans are available`() {
        println("\n=== Checking Agent bean availability ===")
        
        // Check if TripperAgent class is a bean
        val tripperAgentBeans = applicationContext.getBeansOfType(TripperAgent::class.java)
        println("TripperAgent beans found: ${tripperAgentBeans.size}")
        tripperAgentBeans.forEach { (name, bean) -> 
            println("  - Bean name: $name, class: ${bean::class.qualifiedName}")
        }
        
        // Check if OtherTripperAgent class is a bean
        val otherTripperAgentBeans = applicationContext.getBeansOfType(com.embabel.agent.OtherTripperAgent::class.java)
        println("OtherTripperAgent beans found: ${otherTripperAgentBeans.size}")
        otherTripperAgentBeans.forEach { (name, bean) -> 
            println("  - Bean name: $name, class: ${bean::class.qualifiedName}")
        }
        
        // Check if TripperConfig is available
        try {
            val tripperConfig = applicationContext.getBean(TripperConfig::class.java)
            println("TripperConfig bean found: ${tripperConfig::class.qualifiedName}")
        } catch (e: Exception) {
            println("TripperConfig bean NOT found: ${e.message}")
        }
        
        // Check if BraveImageSearchService is available
        try {
            val braveService = applicationContext.getBean(com.embabel.agent.BraveImageSearchService::class.java)
            println("BraveImageSearchService bean found: ${braveService::class.qualifiedName}")
        } catch (e: Exception) {
            println("BraveImageSearchService bean NOT found: ${e.message}")
        }
        
        // List all beans in org.example.travel.agent package
        val allBeanNames = applicationContext.beanDefinitionNames
        val travelAgentBeans = allBeanNames.filter { beanName ->
            try {
                val bean = applicationContext.getBean(beanName)
                bean::class.qualifiedName?.startsWith("org.example.travel.agent") == true
            } catch (e: Exception) {
                false
            }
        }
        println("\nBeans in org.example.travel.agent package: ${travelAgentBeans.size}")
        travelAgentBeans.forEach { println("  - $it") }
        
        // List all beans in com.embabel.agent package
        val embabelAgentBeans = allBeanNames.filter { beanName ->
            try {
                val bean = applicationContext.getBean(beanName)
                bean::class.qualifiedName?.startsWith("com.embabel.agent") == true
            } catch (e: Exception) {
                false
            }
        }
        println("\nBeans in com.embabel.agent package: ${embabelAgentBeans.size}")
        embabelAgentBeans.forEach { println("  - $it") }
        
        // Show discovered agents
        val agents = agentPlatform.agents()
        println("\nAgents discovered by AgentPlatform: ${agents.size}")
        agents.forEach { agent ->
            println("  - ${agent.name} (${agent.javaClass.name})")
        }
        
        println("=== End debug info ===\n")
    }
}
