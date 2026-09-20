package com.klef.soa.sdp.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.klef.soa.sdp.entity.User;

public interface UserRepository extends JpaRepository<User, Long> {
}