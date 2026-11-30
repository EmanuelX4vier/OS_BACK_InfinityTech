package com.infinity.os.controller;

import com.infinity.os.dto.userdto.*;
import com.infinity.os.dto.userdto.pass.UserAdminResetPassDTO;
import com.infinity.os.dto.userdto.pass.UserPassChangeDTO;
import com.infinity.os.dto.userdto.update.UserUpdateDTO;
import com.infinity.os.service.user.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    //CRUD
    //Create só no Auth.

    //Read
    @GetMapping("/{userId}")
    public ResponseEntity<UserResponseDTO> searchUser(@PathVariable Long userId) {
        UserResponseDTO user = userService.searchUser(userId);
        return ResponseEntity.ok(user);
    }

    //Update
    @PatchMapping("/me")
    public ResponseEntity<UserResponseDTO> updateUser(@RequestBody @Valid UserUpdateDTO dto) {
        UserResponseDTO update = userService.updateUser(dto);
        return ResponseEntity.ok(update);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PatchMapping("/me/password")
    void passChange(@RequestBody @Valid UserPassChangeDTO dto){
        userService.passChange(dto);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PatchMapping("/{userId}/password/reset")
    void resetUserPass(@PathVariable Long userId, @RequestBody @Valid UserAdminResetPassDTO dto){
        userService.resetUserPass(userId, dto);
    }

    //Delete
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/{userId}/delete")
    public void deleteUser(@PathVariable Long userId) {
        userService.deleteUser(userId);
    }
}