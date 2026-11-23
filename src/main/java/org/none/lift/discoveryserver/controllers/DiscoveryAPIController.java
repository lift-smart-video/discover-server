// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

package org.none.lift.discoveryserver.controllers;

import org.none.lift.discoveryserver.dtos.DeviceDTO;
import org.none.lift.discoveryserver.dtos.ResponseDTO;
import org.none.lift.discoveryserver.services.SensorAsAPIAgentService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Objects;

@RestController
@RequiredArgsConstructor
public class DiscoveryAPIController {
    private final Logger logger = LoggerFactory.getLogger(DiscoveryAPIController.class);

    private final SensorAsAPIAgentService sensorAsAPIAgentService;
    ObjectMapper objectMapper = new ObjectMapper();

    @GetMapping
    public ResponseEntity<String> sampleAPI() {
        return ResponseEntity.ok("Hello World");
    }

    @PostMapping("/devices/credentials/mac-address")
    public ResponseEntity<ResponseDTO> macAndCredentials(@RequestBody List<DeviceDTO> deviceDTOs) {
        logger.info("Device Objects: {}", deviceDTOs);
        try {
            logger.info("Receive Device Object: {}", objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(deviceDTOs));
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
        ResponseDTO responseObject = new ResponseDTO();
        responseObject.setSuccess(Boolean.TRUE);
        responseObject.setMessage("success");
        List<DeviceDTO> deviceDTOS = sensorAsAPIAgentService.findCredentialsByMACAddress(deviceDTOs);
        responseObject.setData(deviceDTOS);
        return ResponseEntity.ok(responseObject);
    }

    @PostMapping("/devices")
    public ResponseEntity<ResponseDTO> updateDevice(@RequestBody DeviceDTO deviceDTO) {
        logger.info("Update Device API CAll : {}", deviceDTO);

        ResponseDTO responseObject = new ResponseDTO();
        responseObject.setSuccess(Boolean.TRUE);
        responseObject.setMessage("success");

        if (validateDevice(deviceDTO)) {
            responseObject.setData(deviceDTO);
            deviceDTO.setProcessed(false);
            return ResponseEntity.ok(responseObject);
        }
        DeviceDTO responseDeviceDTO = sensorAsAPIAgentService.updateDevice(deviceDTO);
        if (Objects.nonNull(responseDeviceDTO)) {
            deviceDTO.setProcessed(true);
            responseObject.setData(responseDeviceDTO);
        }
        logger.info("Device Object: {}", responseDeviceDTO);
        try {
            logger.info("JSON Pretty Print Object: {}", objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(deviceDTO));
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }

        return ResponseEntity.ok(responseObject);
    }

    private boolean validateDevice(DeviceDTO deviceDTO) {
        return deviceDTO.getDeviceInformationResponse() == null || deviceDTO.getSystemDateAndTimeResponse() == null ||
                deviceDTO.getNetworkInterfacesResponse() == null || deviceDTO.getCapabilitiesResponse() == null ||
                deviceDTO.getServicesResponse() == null || deviceDTO.getProfilesResponse() == null ||
                deviceDTO.getStreamUriResponses().isEmpty();
    }
}
