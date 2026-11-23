// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

package org.none.lift.discoveryserver;

import org.none.lift.discoveryserver.dtos.DeviceDTO;
import fence.util.ConfigurationData;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import sensoraas_api.agent.AgentManager;
import sensoraas_api.agent.SensoraasAgentHandler;
import sensoraas_api.handler.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@SpringBootApplication
public class DiscoveryServerApplication {
    @Value("${apiServer.configFilePath}")
    private String configFilePath;

    public static void main(String[] args) {
        SpringApplication.run(DiscoveryServerApplication.class, args);
    }

    public static Map<String, List<DeviceDTO>> agentDevicesCache = new HashMap<>();

    @Bean
    public SensoraasAgentHandler sensoraasAgentHandler() throws Exception {
        String[] argv = new String[2];
        argv[0] = "-c";
        argv[1] = configFilePath;
        ConfigurationData conf = new ConfigurationData(argv);
        ObjectLocators locator = ObjectLocators.createLocator(conf);
        AuthourisationManager am = new AuthourisationManager(locator);
        SensoraaSHandler sh = new SensoraaSHandler(am);
        AgentManager agentManager = new AgentManager(locator, sh);
        return new SensoraasAgentHandler(agentManager, sh);
    }

    @Bean
    public SensoraaSDiscoveryHandler sensoraaSDiscoveryHandler() throws Exception {
        String[] argv = new String[2];
        argv[0] = "-c";
        argv[1] = configFilePath;
        ConfigurationData conf = new ConfigurationData(argv);
        ObjectLocators locator = ObjectLocators.createLocator(conf);
        AuthourisationManager am = new AuthourisationManager(locator);
        SensoraaSHandler sh = new SensoraaSHandler(am);
        DeviceManager deviceManager = new DeviceManager(locator, sh);
        return new SensoraaSDiscoveryHandler(deviceManager, sh);
    }
}
