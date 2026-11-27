// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

package org.none.lift.discoveryserver;

import org.none.lift.discoveryserver.dtos.DeviceDTO;
import org.none.lift.discoveryserver.services.SensorAsAPIAgentService;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.core.exc.JacksonIOException;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.File;
import java.io.IOException;

@SpringBootTest
class DiscoveryServerApplicationTests {
    private final Logger logger = LoggerFactory.getLogger(DiscoveryServerApplicationTests.class);
    @Autowired
    private ObjectMapper mapper;
    // ObjectMapper mapper = new ObjectMapper();

    @Autowired
    SensorAsAPIAgentService sensorAsAPIAgentService;

    @Test
    void contextLoads() {
    }

    @Test
    void saveDevice() {
        logger.info("Executing saveDevice Test");
        DeviceDTO deviceDTO = null;
        try {
            deviceDTO = mapper.readValue(new File("src/test/resources/sample_device.json"), DeviceDTO.class);
            logger.info("Device Read: {}", deviceDTO);
        } catch (JacksonIOException e) {
            logger.error("Exception occurred during reading of sample device file ", e);
        }

        assert deviceDTO != null;


    }
}
