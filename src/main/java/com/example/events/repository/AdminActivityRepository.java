package com.example.events.repository;

import com.example.events.entity.AdminActivity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface AdminActivityRepository extends JpaRepository<AdminActivity,Long> { Page<AdminActivity> findAllByOrderByCreatedAtDesc(Pageable pageable); }
