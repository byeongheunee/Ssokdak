// File: src/main/java/com/ssafy/ssokdak/device/repository/DeviceRepository.java
package com.ssafy.ssokdak.device.repository;

import com.ssafy.ssokdak.device.entity.Device;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DeviceRepository extends JpaRepository<Device, Long> {
    Optional<Device> findBySerial(String serial);
}