package com.smu.capstone.dto;


import com.smu.capstone.entities.User;
import lombok.*;


public class UserDTO {

    /**
     * SMU 포털 사용자 정보를 담는 데이터 클래스
     * Python의 Dict[str, Any] 반환값을 Java 객체로 표현
     */
    public static class UserInfo {
        private String userId;
        private String userName;
        private String major;
        private String profileImg;
        private String profileImgBase64;

        public UserInfo() {
        }

        public UserInfo(String userId, String userName, String major, String profileImg) {
            this.userId = userId;
            this.userName = userName;
            this.major = major;
            this.profileImg = profileImg;
        }

        // Getters and Setters
        public String getUserId() {
            return userId;
        }

        public void setUserId(String userId) {
            this.userId = userId;
        }

        public String getUserName() {
            return userName;
        }

        public void setUserName(String userName) {
            this.userName = userName;
        }

        public String getMajor() {
            return major;
        }

        public void setMajor(String major) {
            this.major = major;
        }

        public String getProfileImg() {
            return profileImg;
        }

        public void setProfileImg(String profileImg) {
            this.profileImg = profileImg;
        }

        public String getProfileImgBase64() {
            return profileImgBase64;
        }

        public void setProfileImgBase64(String profileImgBase64) {
            this.profileImgBase64 = profileImgBase64;
        }

        @Override
        public String toString() {
            return String.format(
                    "UserInfo{userId='%s', userName='%s', major='%s', profileImg='%s', hasBase64=%s}",
                    userId, userName, major, profileImg, (profileImgBase64 != null && !profileImgBase64.isEmpty())
            );
        }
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
