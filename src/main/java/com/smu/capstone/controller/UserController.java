package com.smu.capstone.controller;

import com.smu.capstone.dto.UserDTO;
import com.smu.capstone.entities.User;
import com.smu.capstone.global.BaseException;
import com.smu.capstone.global.BaseResponse;
import com.smu.capstone.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }


    @PostMapping("/login")
    public BaseResponse<UserDTO.LoginResponse> userLogin(@RequestBody UserDTO.LoginRequest loginRequest) throws BaseException {

        return new BaseResponse<>(userService.login(loginRequest));

    }
    @PostMapping("/join")
    public BaseResponse<UserDTO.RegisterResponse> userRegister(@RequestBody UserDTO.RegisterRequest registerRequest) throws BaseException {
        return new BaseResponse<>(userService.register(registerRequest));

    }

    @GetMapping("/my")
    public BaseResponse<UserDTO.userHomeDTO> userHome() throws BaseException {
//        public BaseResponse<UserDTO.userHomeDTO> userHome() throws BaseException {

            return new BaseResponse<>(userService.home());

    }

}
