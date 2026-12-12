package com.example.campuslostfound.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.campuslostfound.model.Item;

@Repository
public interface ItemRepository extends JpaRepository<Item, Long> {

    List<Item> findByNameContainingIgnoreCase(String name);

    List<Item> findByCategory(String category);

    List<Item> findByUserId(Long userId);

    List<Item> findByNameContainingIgnoreCaseAndCategory(
            String name, String category);
}