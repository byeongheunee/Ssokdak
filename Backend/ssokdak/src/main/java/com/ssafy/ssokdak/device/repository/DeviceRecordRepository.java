package com.ssafy.ssokdak.device.repository;

import com.ssafy.ssokdak.device.entity.DeviceRecord;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeviceRecordRepository extends JpaRepository<DeviceRecord, Long> {}