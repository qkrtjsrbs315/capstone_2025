package com.smu.capstone.dto;


import com.smu.capstone.entities.User;
import lombok.*;


public class UserDTO {


    @NoArgsConstructor
    @AllArgsConstructor
    @Getter
    @Setter
    public static class userInfoDTO{

        String userId;       // 예: 202310925 (li.major의 data-uid)
        String userName;     // 예: 박선균 (li.name에서 '님' 제거)
        String major;        // 예: 컴퓨터과학전공 (li.major 텍스트)
        String profileImg;    // 예: https://smul.smu.ac.kr/CmnPhoto/elinkphoto.do?p=...
    }
    @NoArgsConstructor
    @AllArgsConstructor
    @Getter
    @Setter
    public static class LoginRequest {
        private String userId;
        private String userPassword;
    }

    @NoArgsConstructor
    @AllArgsConstructor
    @Getter
    @Setter
    public static class LoginResponse {
        private String userName;
        private String jwtToken;
        private String roleType;
        private String message;
        private Boolean success;

        public LoginResponse(String jwtToken, User user1, Boolean success, String message) {
            this.jwtToken = jwtToken;
            this.userName = user1.getUserId();
            this.roleType = user1.getRole().toString();
            this.success = success;
            this.message = message;
        }
        public LoginResponse(Boolean success, String message) {
            this.jwtToken = null;
            this.userName = null;
            this.roleType =  null;
            this.success = success;
            this.message = message;
        }
    }

    @NoArgsConstructor
    @AllArgsConstructor
    @Getter
    @Setter
    public static class RegisterRequest {
        private String nickName;
        private String userId;
        private String userPassword;
    }

    @NoArgsConstructor
    @AllArgsConstructor
    @Getter
    @Setter
    public static class RegisterResponse {
        private User user;
        private String roleType;
        private String message;
        private Boolean success;

        public RegisterResponse(User user1, Boolean success, String message) {
            this.user = user1;
            this.roleType = user1.getRole().toString();
            this.success = success;
            this.message = message;
        }
        public RegisterResponse(Boolean success, String message) {
            this.user = null;
            this.roleType = null;
            this.success = success;
            this.message = message;
        }
    }

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class userHomeDTO{
        public String userId;
        public String userName;

    }

}
