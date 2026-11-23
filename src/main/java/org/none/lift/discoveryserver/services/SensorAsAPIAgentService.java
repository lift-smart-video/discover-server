// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

package org.none.lift.discoveryserver.services;

import org.none.lift.discoveryserver.dtos.AgentConfigDTO;
import org.none.lift.discoveryserver.dtos.CredentialsDTO;
import org.none.lift.discoveryserver.dtos.DeviceDTO;
import org.none.lift.discoveryserver.dtos.NetworkInterfacesDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.thrift.TException;
import org.onvif.ver10.media.wsdl.GetStreamUriResponse;
import org.onvif.ver10.schema.NetworkInterface;
import org.onvif.ver10.schema.Profile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import sensoraas_api.agent.SensoraasAgentHandler;
import sensoraas_api.api.*;
import sensoraas_api.handler.DeviceProxy;
import sensoraas_api.handler.SensoraaSDiscoveryHandler;

import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class SensorAsAPIAgentService {

    private final Logger logger = LoggerFactory.getLogger(SensorAsAPIAgentService.class);

    private final SensoraasAgentHandler sensoraasAgentHandler;
    private final SensoraaSDiscoveryHandler sensoraaSDiscoveryHandler;
    @Value("${apiServer.name}")
    private String apiServerName;
    @Value("${apiServer.authority}")
    private String apiServerAuthority;
    @Value("${apiServer.role}")
    private int apiServerRole;

    public SensoraaSContext establishAgentContext(String authority, String name, Roles role) {
        logger.debug("establishContext");
        Party party = new Party();
        party.setName(name);
        party.setRole(role);

        AppOrgRoleContext appOrgRoleContext = new AppOrgRoleContext();
        appOrgRoleContext.setAuthority(authority);
        appOrgRoleContext.setAgent(party);
        try {
            SensoraaSContext sensoraaSContext = sensoraasAgentHandler.establishContext(appOrgRoleContext, null);
            logger.info("Context Established {}", sensoraaSContext);
            return sensoraaSContext;
        } catch (TException e) {
            logger.error("Exception occurred during establishAgentContext API Call ", e);
            throw new RuntimeException(e);
        }
    }

    public SensoraaSContext establishDeviceContext(String authority, String name, Roles role) {
        logger.debug("establishContext");
        Party party = new Party();
        party.setName(name);
        party.setRole(role);

        AppOrgRoleContext appOrgRoleContext = new AppOrgRoleContext();
        appOrgRoleContext.setAuthority(authority);
        appOrgRoleContext.setAgent(party);
        try {
            SensoraaSContext sensoraaSContext = sensoraaSDiscoveryHandler.establishContext(appOrgRoleContext, null);
            logger.info("Context Established {}", sensoraaSContext);
            return sensoraaSContext;
        } catch (TException e) {
            logger.error("Exception occurred during establishDeviceContext API Call ", e);
            throw new RuntimeException(e);
        }
    }

    public List<DeviceDTO> findCredentialsByMACAddress(List<DeviceDTO> deviceDTOS) {

        SensoraaSContext sensoraasAgentContext = establishAgentContext(apiServerAuthority, apiServerName, Roles.findByValue(apiServerRole));
        SensoraaSContext sensoraaSDeviceContext = establishDeviceContext(apiServerAuthority, apiServerName, Roles.findByValue(apiServerRole));

        for (DeviceDTO deviceDTO : deviceDTOS) {
            PhysAddr physAddr = new PhysAddr();
            physAddr.mac_identifier = new MACDev(deviceDTO.getMacAddress());

            DeviceInfo deviceInfo = null;

            try {
                deviceInfo = sensoraaSDiscoveryHandler.findDeviceByPhysAddr(physAddr, sensoraaSDeviceContext);
            } catch (TException e) {
                logger.error("Exception occurred during findDeviceByPhysAddr API Call ", e);
                logger.error("Exception occurred during findDeviceByPhysAddr API Call, IP:{} , MAC: {}", deviceDTO.getIpAddress(), deviceDTO.getMacAddress());
            }
            if (Objects.nonNull(deviceInfo)) {
                logger.debug("Device Information Found For PhysAddress {}", physAddr.mac_identifier.getMAC());
                deviceDTO.setWhitelisted(Boolean.TRUE);
            } else {
                logger.debug("Device Information Not Found For PhysAddress {}", physAddr.mac_identifier.getMAC());
            }
            if (deviceDTO.isWhitelisted()) {
                Credentials credentials = null;
                CredentialsDTO credentialsDTO = new CredentialsDTO();
                try {
                    credentials = sensoraasAgentHandler.getCredentials(physAddr, sensoraasAgentContext);
                    logger.debug("Fetch Credentials Completed");
                } catch (SensoraaSException e) {
                    logger.error("Exception occurred during getCredentials API Call, Setting credentials as null ", e);
                }
                if (Objects.nonNull(credentials)) {
                    credentialsDTO.setPassword(credentials.getPassword());
                    credentialsDTO.setUsername(credentials.getUserId());
                    deviceDTO.setCredentialsDTO(credentialsDTO);
                    deviceDTO.setHasCredentials(Boolean.TRUE);
                }
            }
        }
        sensoraasAgentContext.clear();
        sensoraaSDeviceContext.clear();
        return deviceDTOS;
    }

    public DeviceDTO updateDevice(DeviceDTO deviceDTO) {

        SensoraaSContext sensoraasAgentContext = establishAgentContext(apiServerAuthority, apiServerName, Roles.findByValue(apiServerRole));
        SensoraaSContext sensoraaSDeviceContext = establishDeviceContext(apiServerAuthority, apiServerName, Roles.findByValue(apiServerRole));


        DeviceInfo deviceInfo = null;

        PhysAddr physAddr = new PhysAddr();
        physAddr.mac_identifier = new MACDev(deviceDTO.getMacAddress());
        try {
            deviceInfo = sensoraaSDiscoveryHandler.findDeviceByPhysAddr(physAddr, sensoraaSDeviceContext);
        } catch (TException e) {
            logger.error("Exception occurred during finding device by PhysAddress ", e);
            logger.error("Exception occurred during finding device by PhysAddress MAC: {}, IP: {}", deviceDTO.getMacAddress(), deviceDTO.getIpAddress());
            throw new RuntimeException("Unable to Update Device as Device Object is Null. Critical change has happened as Device Should always be found here");
        }

        if (deviceInfo == null) {
            throw new RuntimeException("Invalid Request.. Device Not Available");
        }

        deviceInfo.setManufacturer(deviceDTO.getDeviceInformationResponse().getManufacturer());
        deviceInfo.setModel(deviceDTO.getDeviceInformationResponse().getModel());
        deviceInfo.setFirmware_version(deviceDTO.getDeviceInformationResponse().getFirmwareVersion());
        deviceInfo.setSerial_number(deviceDTO.getDeviceInformationResponse().getSerialNumber());
        deviceInfo.setHardware_id(deviceDTO.getDeviceInformationResponse().getHardwareId());

        Optional<NetworkInterface> networkInterface = deviceDTO.getNetworkInterfacesResponse().getNetworkInterfaces().stream().filter(e -> e.getInfo().getHwAddress().replace(":", "-").toLowerCase().equals(deviceDTO.getMacAddress())).findFirst();

        DeviceProxy deviceProxy = new DeviceProxy(deviceInfo);

        for (PhysAddr pa : deviceInfo.phys_identifiers) {
            logger.info("UpdateDeviceInfo PhysAddr: {} for device uid: {}", pa, deviceInfo.getUid());

            if (deviceDTO.getMacAddress().equals(pa.mac_identifier.getMAC()) && networkInterface.isPresent()) {
                logger.info("Found PhysAddr: {} for device uid: {} : IPADDRS: {}", pa, deviceInfo.getUid(), deviceProxy.ipAddrs);

                String iFKey = DeviceProxy.phyKey(pa);

                IPAddress srcIPAddress = deviceProxy.ipAddrs.get(iFKey);
                srcIPAddress.setIpv4(networkInterface.get().getIPv4().isEnabled() ? (networkInterface.get().getIPv4().getConfig().isDHCP() ? networkInterface.get().getIPv4().getConfig().getFromDHCP().getAddress() : networkInterface.get().getIPv4().getConfig().getManual().get(0).getAddress()) : null);
                pa.setToken(networkInterface.get().getToken());
                try {
                    sensoraaSDiscoveryHandler.updateDeviceIPAddress(pa, srcIPAddress, sensoraaSDeviceContext);
                    logger.info("Update Device IP Address : {} for device uid: {}", srcIPAddress, deviceInfo.getUid());
                    sensoraasAgentHandler.updateDevicePhysicalAddressSQL(deviceInfo, pa, sensoraasAgentContext);
                    logger.info("Update Device Physical Address: {} for device uid: {}", pa, deviceInfo.getUid());
                } catch (TException e) {
                    logger.error("Exception occurred during UpdateDevice - IPAddress ", e);
                    logger.error("Exception occurred during UpdateDevice - IPAddress MAC: {}, IP: {}", deviceDTO.getMacAddress(), deviceDTO.getIpAddress());
                    throw new RuntimeException("Unable to Update Device IP Address Device ");
                }
            } else {
                logger.info("Update Device PhysAddr : {} for device uid: {}", pa, deviceInfo.getUid());
            }
        }

        List<Streams> streamsList = new ArrayList<>();

        boolean areStreamsDeleted = false;
        try {
            streamsList = sensoraasAgentHandler.getStreamsByDevice(deviceInfo, sensoraasAgentContext);
            if (Objects.nonNull(streamsList) && !streamsList.isEmpty()) {
                logger.info("UpdateDevice - Streams size found: {}", streamsList.size());
                int updateCount = sensoraasAgentHandler.deleteDeviceStreams(deviceInfo, sensoraasAgentContext);
                logger.info("UpdateDevice - Deleted Streams: {} ", updateCount);
                if (updateCount > 0) {
                    areStreamsDeleted = true;
                }
            } else {
                logger.info("UpdateDevice with Streams size found: 0");
                areStreamsDeleted = true;
            }
        } catch (TException e) {
            logger.error("Exception occurred during UpdateDevice - Streams ", e);
            logger.error("Exception occurred during UpdateDevice - Streams MAC: {}, IP: {}", deviceDTO.getMacAddress(), deviceDTO.getIpAddress());
            throw new RuntimeException("Unable to find Streams by Device");
        }

        if (areStreamsDeleted) {
            streamsList = new ArrayList<>();
            for (Map.Entry<String, GetStreamUriResponse> streamUriResponseEntry : deviceDTO.getStreamUriResponses().entrySet()) {
                Profile profile = deviceDTO.getProfilesResponse()
                        .getProfiles()
                        .stream()
                        .filter(e -> e.getToken().equals(streamUriResponseEntry.getKey()))
                        .findFirst()
                        .orElse(null);
                if (profile != null) {
                    Streams streams = new Streams();
                    streams.setUrl(streamUriResponseEntry.getValue().getMediaUri().getUri());
                    streams.setResolution(String.valueOf(profile.getVideoEncoderConfiguration().getResolution().getWidth()).concat("x").concat(String.valueOf(profile.getVideoEncoderConfiguration().getResolution().getHeight())));
                    streams.setProtcol(streamUriResponseEntry.getValue().getMediaUri().getUri().contains("rtsp") ? "RTSP" : "HTTP");
                    streams.setCodec(profile.getVideoEncoderConfiguration().getEncoding().toString());
                    streamsList.add(streams);
                }
            }
        }

        try {

            logger.info("Updating Device with Following details : {}", deviceInfo);

            sensoraasAgentHandler.updateDevice(deviceInfo, streamsList, sensoraasAgentContext);
        } catch (TException e) {
            logger.error("Exception occurred during updateDevice Operation ", e);
            logger.error("Exception occurred during updateDevice Operation IP: {} MAC: {} ", deviceDTO.getIpAddress(), deviceDTO.getMacAddress());
            throw new RuntimeException("Exception occurred during Update Device Operation for IP: " + deviceDTO.getIpAddress());
        }

        return deviceDTO;
    }

    public AgentConfigDTO findAgentConfigurationByMACAddress(String macAddress) {
        SensoraaSContext sensoraasAgentContext = establishAgentContext(apiServerAuthority, apiServerName, Roles.findByValue(apiServerRole));

        AgentConfiguration agentConfiguration = null;

        try {
            logger.info("findAgentConfigByMACAddress - MAC Address : {}", macAddress);
            agentConfiguration = sensoraasAgentHandler.findAgentConfigurationByMACAddress(macAddress, sensoraasAgentContext);
        } catch (TException e) {
            logger.error("Exception occurred during findAgentConfigByMACAddress Operation ", e);
            logger.error("Exception occurred during findAgentConfigByMACAddress Operation MAC: {} ", macAddress);
            throw new RuntimeException("Exception occurred findAgentConfigByMACAddress Operation for MAC: " + macAddress);
        }

        sensoraasAgentContext.clear();
        if (Objects.nonNull(agentConfiguration)) {
            return getAgentConfigDTO(agentConfiguration);
        } else {
            logger.error("Agent Configuration Not Found in Database for MAC: {}", macAddress);
            return null;
        }
    }

    private AgentConfigDTO getAgentConfigDTO(AgentConfiguration agentConfiguration) {
        AgentConfigDTO agentConfigDTO = new AgentConfigDTO();
        agentConfigDTO.setAgentID(agentConfiguration.getAgentId());
        agentConfigDTO.setAgentSchedule(agentConfiguration.getAgentSchedule());
        agentConfigDTO.setConfigurationCheckSchedule(agentConfiguration.getConfigurationCheckSchedule());
        agentConfigDTO.setHasScheduleUpdated(agentConfiguration.isHasScheduleUpdated());
        agentConfigDTO.setIgnoreSSLVerification(agentConfiguration.isIgnoreSslVerification());
        agentConfigDTO.setForceProcess(agentConfiguration.isForceProcess());
        return agentConfigDTO;
    }

    public NetworkInterfacesDTO filterMACAddress(NetworkInterfacesDTO networkInterfacesDTO) {

        SensoraaSContext sensoraaSContext = establishAgentContext(apiServerAuthority, apiServerName, Roles.findByValue(apiServerRole));

        NetworkInterfacesDTO result = new NetworkInterfacesDTO();
        for (String macAddress : networkInterfacesDTO.getMacAddresses()) {
            PhysAddr physAddr = new PhysAddr();
            physAddr.mac_identifier = new MACDev(macAddress);
            try {
                DeviceInfo deviceInfo = sensoraasAgentHandler.findByPhysAddr(physAddr, sensoraaSContext);
                if (Objects.nonNull(deviceInfo)) {
                    result.getMacAddresses().add(macAddress);
                    break;
                }
            } catch (TException e) {
                logger.error("Exception occurred during findDeviceByPhysAddress", e);
            }
        }

        return result;
    }

    public List<AgentConfigDTO> findAllAgentConfiguration() {
        SensoraaSContext sensoraasAgentContext = establishAgentContext(apiServerAuthority, apiServerName, Roles.findByValue(apiServerRole));
        List<AgentConfiguration> agentConfigurations = null;
        try {
            logger.info("findAllAgentConfiguration");
            agentConfigurations = sensoraasAgentHandler.findAgentConfigurations(sensoraasAgentContext);
        } catch (TException e) {
            logger.error("Exception occurred during findAllAgentConfiguration Operation ", e);
            throw new RuntimeException("Exception occurred findAllAgentConfiguration Operation for MAC: ");
        }

        sensoraasAgentContext.clear();
        if (Objects.nonNull(agentConfigurations)) {
            List<AgentConfigDTO> agentConfigDTOs = new ArrayList<>();

            for (AgentConfiguration agentConfiguration : agentConfigurations) {
                agentConfigDTOs.add(getAgentConfigDTO(agentConfiguration));
            }

            return agentConfigDTOs;
        } else {
            return Collections.emptyList();
        }
    }
}
