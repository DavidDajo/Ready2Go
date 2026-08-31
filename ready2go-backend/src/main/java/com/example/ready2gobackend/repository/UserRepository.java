package com.example.ready2gobackend.repository;

import com.example.ready2gobackend.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {}
