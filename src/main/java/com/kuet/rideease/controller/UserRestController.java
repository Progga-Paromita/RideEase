package com.kuet.rideease.controller;

import com.kuet.rideease.dto.FavoriteLocationDto;
import com.kuet.rideease.dto.UserDto;
import com.kuet.rideease.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserRestController {

    private final UserService userService;

    @GetMapping
    public ResponseEntity<List<UserDto>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserDto> getUserById(@PathVariable Long id) {
        return ResponseEntity.ok(userService.getUserById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<UserDto> updateUser(@PathVariable Long id,
                                              @Valid @RequestBody UserDto.UpdateRequest request) {
        return ResponseEntity.ok(userService.updateProfile(id, request));
    }

    @PatchMapping("/{id}/account-status")
    public ResponseEntity<UserDto> updateAccountStatus(@PathVariable Long id,
                                                       @Valid @RequestBody UserDto.AccountStatusRequest request) {
        return ResponseEntity.ok(userService.updateAccountStatus(id, request.getActive()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/favorite-locations")
    public ResponseEntity<List<FavoriteLocationDto>> getFavoriteLocations(@PathVariable Long id) {
        return ResponseEntity.ok(userService.getFavoriteLocations(id));
    }

    @PostMapping("/{id}/favorite-locations")
    public ResponseEntity<FavoriteLocationDto> addFavoriteLocation(
            @PathVariable Long id,
            @Valid @RequestBody FavoriteLocationDto.Request request) {
        FavoriteLocationDto created = userService.addFavoriteLocation(id, request);
        return ResponseEntity
                .created(URI.create("/api/users/" + id + "/favorite-locations/" + created.getId()))
                .body(created);
    }

    @DeleteMapping("/{id}/favorite-locations/{favId}")
    public ResponseEntity<Void> removeFavoriteLocation(@PathVariable Long id, @PathVariable Long favId) {
        userService.removeFavoriteLocation(id, favId);
        return ResponseEntity.noContent().build();
    }
}
