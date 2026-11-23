// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

package org.none.lift.discoveryserver.controllers;

import org.none.lift.discoveryserver.DiscoveryServerApplication;
import org.none.lift.discoveryserver.dtos.AgentConfigDTO;
import org.none.lift.discoveryserver.dtos.DeviceDTO;
import org.none.lift.discoveryserver.dtos.NetworkInterfacesDTO;
import org.none.lift.discoveryserver.dtos.ResponseDTO;
import org.none.lift.discoveryserver.services.SensorAsAPIAgentService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Objects;

@RestController
@RequiredArgsConstructor
public class AgentConfigAPIController {
    private final Logger logger = LoggerFactory.getLogger(AgentConfigAPIController.class);

    private final SensorAsAPIAgentService sensorAsAPIAgentService;

    @GetMapping(value = {"/agent/config/{macAddress}", "/agent/config"})
    public ResponseEntity<ResponseDTO> readAgentConfigByAgentID(@PathVariable(name = "macAddress", required = false) String macAddress) {
        logger.info("Executing readAgentConfigByMACAddress: {}", macAddress);

        ResponseDTO responseDTO = new ResponseDTO();
        if (Objects.isNull(macAddress)) {
            responseDTO.setData(sensorAsAPIAgentService.findAllAgentConfiguration());
        } else {
            responseDTO.setData(sensorAsAPIAgentService.findAgentConfigurationByMACAddress(macAddress));
        }
        responseDTO.setMessage("success");
        responseDTO.setSuccess(true);
        logger.info("Finished readAgentConfig for MAC Address: {}", macAddress);

        return ResponseEntity.ok(responseDTO);
    }

    @PostMapping(value = {"/agent/mac-address"})
    public ResponseEntity<ResponseDTO> findAndFilterMAC(@RequestBody NetworkInterfacesDTO networkInterfacesDTO) {
        logger.info("Executing findAndFilterMAC: {}", networkInterfacesDTO);

        ResponseDTO responseDTO = new ResponseDTO();
        networkInterfacesDTO = sensorAsAPIAgentService.filterMACAddress(networkInterfacesDTO);
        responseDTO.setMessage("success");
        responseDTO.setSuccess(true);
        responseDTO.setData(networkInterfacesDTO);
        logger.info("Finished findAndFilterMAC for AgentId: {}", networkInterfacesDTO);

        return ResponseEntity.ok(responseDTO);
    }

    @PostMapping(value = {"/agent/devices/{macAddress}"})
    public ResponseEntity<ResponseDTO> storeDevicesForWhitelisting(@PathVariable(name = "macAddress") String macAddress, @RequestBody List<DeviceDTO> devices) {
        logger.info("Executing storeDevicesForWhitelisting - ProActive Lookup is enabled for Agent with MAC: {}", macAddress);

        ResponseDTO responseDTO = new ResponseDTO();

        AgentConfigDTO agentConfigDTO = sensorAsAPIAgentService.findAgentConfigurationByMACAddress(macAddress);
        if (Objects.nonNull(agentConfigDTO)) {
            logger.debug("storeDevicesForWhitelisting Agent Found with MAC: {}", macAddress);
            DiscoveryServerApplication.agentDevicesCache.put(macAddress, devices);
            responseDTO.setMessage("success");
            responseDTO.setSuccess(true);
        } else {
            responseDTO.setMessage("failure");
            responseDTO.setSuccess(false);
            logger.warn("Executed storeDevicesForWhitelisting - ProActive Lookup is enabled for Agent with MAC: {}. Agent Doesn't Exist in the System", devices);
        }

        return ResponseEntity.ok(responseDTO);
    }
}
