package com.smu.capstone.entities;


import com.smu.capstone.global.BaseEntity;
import com.smu.capstone.global.enums.RoleType;
import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Entity
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class User extends BaseEntity {

    // getter, setter
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String userName;
    private String userId;

    private String userPassword;

    @Enumerated(EnumType.STRING)
    private RoleType role;


    // toString() (디버깅 용으로 추가 가능)
    @Override
    public String toString() {
        return "User{" +
                "id=" + id +
                ", nickname='" + userName + '\'' +
                ", userid='" + userId + '\'' +
                ", userpw='" + userPassword + '\'' +
                '}';
    }
}
