
package com.example.campuslostfound.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.example.campuslostfound.model.Item;
import com.example.campuslostfound.model.User;
import com.example.campuslostfound.repository.ItemRepository;
import com.example.campuslostfound.repository.UserRepository;

@RestController
@RequestMapping("/api/items")
public class ItemController {

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private UserRepository userRepository;

    // Get all items, search and filter
    @GetMapping
    public List<Item> getAllItems(
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "") String category) {

        if (!keyword.isBlank() && !category.isBlank()) {
            return itemRepository
                .findByNameContainingIgnoreCaseAndCategory(
                    keyword, category);
        }

        if (!keyword.isBlank()) {
            return itemRepository
                .findByNameContainingIgnoreCase(keyword);
        }

        if (!category.isBlank()) {
            return itemRepository.findByCategory(category);
        }

        return itemRepository.findAll();
    }

    // Get item details
    @GetMapping("/{id}")
    public ResponseEntity<?> getItem(@PathVariable Long id) {

        Item item = itemRepository.findById(id).orElse(null);

        if (item == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(item);
    }

    // Post a lost or found item
    @PostMapping
    public ResponseEntity<?> addItem(
            @RequestBody Item item,
            Authentication authentication) {

        User user = getCurrentUser(authentication);

        if (user == null) {
            return ResponseEntity.status(401).body(
                Map.of("message", "Please log in."));
        }

        if (!isValidItem(item)) {
            return ResponseEntity.badRequest().body(
                Map.of("message", "Please enter valid item information."));
        }

        item.setId(null);
        item.setUser(user);
        item.setStatus(item.getType());

        return ResponseEntity.ok(itemRepository.save(item));
    }

    // Get my posts
    @GetMapping("/my")
    public ResponseEntity<?> getMyItems(
            Authentication authentication) {

        User user = getCurrentUser(authentication);

        if (user == null) {
            return ResponseEntity.status(401).body(
                Map.of("message", "Please log in."));
        }

        return ResponseEntity.ok(
            itemRepository.findByUserId(user.getId()));
    }

    // Edit an item
    @PutMapping("/{id}")
    public ResponseEntity<?> updateItem(
            @PathVariable Long id,
            @RequestBody Item updatedItem,
            Authentication authentication) {

        Item item = itemRepository.findById(id).orElse(null);

        if (item == null) {
            return ResponseEntity.notFound().build();
        }

        if (!isOwner(item, authentication)) {
            return ResponseEntity.status(403).body(
                Map.of("message", "You can only edit your own posts."));
        }

        if (!isValidItem(updatedItem)) {
            return ResponseEntity.badRequest().body(
                Map.of("message", "Please enter valid item information."));
        }

        item.setName(updatedItem.getName());
        item.setCategory(updatedItem.getCategory());
        item.setLocation(updatedItem.getLocation());
        item.setItemDate(updatedItem.getItemDate());
        item.setDescription(updatedItem.getDescription());

        return ResponseEntity.ok(itemRepository.save(item));
    }

    // Delete an item
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteItem(
            @PathVariable Long id,
            Authentication authentication) {

        Item item = itemRepository.findById(id).orElse(null);

        if (item == null) {
            return ResponseEntity.notFound().build();
        }

        if (!isOwner(item, authentication)) {
            return ResponseEntity.status(403).body(
                Map.of("message", "You can only delete your own posts."));
        }

        itemRepository.delete(item);

        return ResponseEntity.ok(
            Map.of("message", "Item deleted successfully."));
    }

    // Update item status
    @PatchMapping("/{id}/status")
    public ResponseEntity<?> updateStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> request,
            Authentication authentication) {

        Item item = itemRepository.findById(id).orElse(null);

        if (item == null) {
            return ResponseEntity.notFound().build();
        }

        if (!isOwner(item, authentication)) {
            return ResponseEntity.status(403).body(
                Map.of("message", "You can only update your own posts."));
        }

        String status = request.get("status");

        if (!item.getType().equals(status)
                && !"Resolved".equals(status)
                && !"Returned".equals(status)) {

            return ResponseEntity.badRequest().body(
                Map.of("message", "Invalid status."));
        }

        item.setStatus(status);

        return ResponseEntity.ok(itemRepository.save(item));
    }

    // Get the current logged-in user
    private User getCurrentUser(Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()) {
            return null;
        }

        return userRepository.findByEmail(
            authentication.getName());
    }

    // Check item ownership
    private boolean isOwner(
            Item item, Authentication authentication) {

        User user = getCurrentUser(authentication);

        return user != null &&
            item.getUser().getId().equals(user.getId());
    }

    // Validate item information
    private boolean isValidItem(Item item) {

        return item.getName() != null
            && !item.getName().isBlank()
            && item.getCategory() != null
            && !item.getCategory().isBlank()
            && item.getLocation() != null
            && !item.getLocation().isBlank()
            && item.getItemDate() != null
            && ("Lost".equals(item.getType())
                || "Found".equals(item.getType()));
    }
}
