package com.smu.capstone.service;


import com.smu.capstone.dto.UserDTO;
import com.smu.capstone.entities.User;
import com.smu.capstone.global.BaseException;
import com.smu.capstone.global.BaseResponseStatus;
import com.smu.capstone.global.enums.RoleType;
import com.smu.capstone.jwt.TokenProvider;
import com.smu.capstone.repository.UserRepository;
import com.smu.capstone.utils.EcampusCrawlerUtil;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final TokenProvider jwtProvider;
    private final BCryptPasswordEncoder bCryptPasswordEncoder = new BCryptPasswordEncoder();

    /**
     * 회원가입
     * - 중복 ID 예외
     * - 중복 닉네임 예외
     */
    @Transactional
    public UserDTO.RegisterResponse register(UserDTO.RegisterRequest request) throws BaseException {
        // 중복 ID 체크
        if (userRepository.findByUserId(request.getUserId()).isPresent()) {
            throw new BaseException(BaseResponseStatus.DUPLICATED_USER_ID);
        }

        // 중복 닉네임 체크
        if (userRepository.findByUserName(request.getNickName()).isPresent()) {
            throw new BaseException(BaseResponseStatus.DUPLICATED_NICKNAME);
        }

        User newUser = User.builder()
                .userName(request.getNickName())
                .userId(request.getUserId())
                .userPassword(bCryptPasswordEncoder.encode(request.getUserPassword()))
                .role(RoleType.USER)
                .build();

        User savedUser = userRepository.save(newUser);
        return new UserDTO.RegisterResponse(savedUser, true, "회원가입 성공");
    }

    /**
     * 로그인
     * - 존재하지 않는 유저 예외
     * - 비밀번호 틀림 예외
     */
    public UserDTO.LoginResponse login(UserDTO.LoginRequest request) throws BaseException {
        // 1. 아이디로 사용자 조회 (없으면 예외)
        User user = userRepository.findByUserId(request.getUserId())
                .orElseThrow(() -> new BaseException(BaseResponseStatus.USER_NOT_FOUND));

        // 2. 비밀번호 불일치 시 예외
        if (!bCryptPasswordEncoder.matches(request.getUserPassword(), user.getUserPassword())) {
            throw new BaseException(BaseResponseStatus.PASSWORD_MISMATCH);
        }

        // 3. JWT 토큰 생성
        String token = jwtProvider.create(user.getUserId(), RoleType.valueOf(user.getRole().toString()));

        // 4. 성공 응답 반환
        return new UserDTO.LoginResponse(token, user, true, "로그인 성공");
    }


    public UserDTO.userHomeDTO home() throws BaseException {
        System.out.println("Home Call");
        try {
//            Long todayWordCount = wrongWordService.calculateTodayStudiedWords(user.getId());
//
//            Long allWordCount = wrongWordService.calculateTotalStudiedWords(user.getId());

//            EcampusCrawlerUtil.runCrawler(user.getUserName(),user.getUserPassword());
            EcampusCrawlerUtil.runCrawler("202310925","qkrtjsrbs159");


            return UserDTO.userHomeDTO.builder()
                    .userId("2023")
                    .userName("asd")

                    .build();


        } catch (Exception e) {
            e.printStackTrace();
            throw new BaseException(BaseResponseStatus.SERVER_ERROR);
        }
    }

}
