package com.smu.capstone.global;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * 에러 코드 관리
 */
@Getter
public enum BaseResponseStatus {
    /**
     * 1000 : 요청 성공
     */
    SUCCESS(true, 1000, "요청에 성공하였습니다.", HttpStatus.OK),

    /**
     * 2000 : Request 오류
     */
    // Common
    REQUEST_ERROR(false, 2000, "입력값을 확인해주세요.", HttpStatus.BAD_REQUEST),
    EMPTY_JWT(false, 2001, "JWT를 입력해주세요.", HttpStatus.BAD_REQUEST),
    INVALID_JWT(false, 2002, "유효하지 않은 JWT입니다.", HttpStatus.UNAUTHORIZED),
    INVALID_USER_JWT(false, 2003, "권한이 없는 유저의 접근입니다.", HttpStatus.FORBIDDEN),

    // users
    USERS_EMPTY_USER_ID(false, 2010, "유저 아이디 값을 확인해주세요.", HttpStatus.BAD_REQUEST),
    USERS_ALREADY_EXIST(false, 2011, "이미 있는 유저입니다.", HttpStatus.CONFLICT),
    DUPLICATED_USER_ID(false, 2012, "이미 있는 아이디입니다.", HttpStatus.CONFLICT),
    DUPLICATED_NICKNAME(false, 2012, "이미 있는 닉네임입니다.", HttpStatus.CONFLICT),

    USER_NOT_FOUND(false, 2013, "존재하지 않는 유저입니다.", HttpStatus.NOT_FOUND),
    PASSWORD_MISMATCH(false, 2014, "비밀번호가 맞지 않습니다.", HttpStatus.UNAUTHORIZED),

    // [POST] /users
    POST_USERS_EMPTY_EMAIL(false, 2015, "이메일을 입력해주세요.", HttpStatus.BAD_REQUEST),
    POST_USERS_INVALID_EMAIL(false, 2016, "이메일 형식을 확인해주세요.", HttpStatus.BAD_REQUEST),
    POST_USERS_EXISTS_EMAIL(false, 2017, "중복된 이메일입니다.", HttpStatus.CONFLICT),
    POST_USERS_NOT_FOUND_EMAIL(false, 2018, "존재하지 않는 이메일입니다.", HttpStatus.NOT_FOUND),

    // category
    POST_CATEGORY_NOT_FOUND(false, 2019, "존재하지 않는 카테고리입니다.", HttpStatus.NOT_FOUND),

    // seller
    POST_SELLER_NOT_FOUND(false, 2020, "존재하지 않는 판매자입니다.", HttpStatus.NOT_FOUND),

    // promotion
    POST_PROMOTION_NOT_FOUND(false, 2021, "존재하지 않는 홍보글입니다.", HttpStatus.NOT_FOUND),

    // store
    POST_STORE_NOT_FOUND(false, 2022, "존재하지 않는 가게입니다.", HttpStatus.NOT_FOUND),

    /**
     * 3000 : Response 오류
     */
    RESPONSE_ERROR(false, 3000, "값을 불러오는데 실패하였습니다.", HttpStatus.INTERNAL_SERVER_ERROR),
    DUPLICATED_EMAIL(false, 3013, "중복된 이메일입니다.", HttpStatus.CONFLICT),
    FAILED_TO_LOGIN(false, 3014, "없는 아이디거나 비밀번호가 틀렸습니다.", HttpStatus.UNAUTHORIZED),

    /**
     * 4000 : Database, Server 오류
     */
    DATABASE_ERROR(false, 4000, "데이터베이스 연결에 실패하였습니다.", HttpStatus.INTERNAL_SERVER_ERROR),
    SERVER_ERROR(false, 4001, "서버와의 연결에 실패하였습니다.", HttpStatus.INTERNAL_SERVER_ERROR),

    MODIFY_FAIL_USERNAME(false, 4014, "유저네임 수정 실패", HttpStatus.BAD_REQUEST),
    MODIFY_FAIL_COMMENT(false, 4015, "댓글 수정 실패", HttpStatus.BAD_REQUEST),

    PASSWORD_ENCRYPTION_ERROR(false, 4011, "비밀번호 암호화에 실패하였습니다.", HttpStatus.INTERNAL_SERVER_ERROR),
    PASSWORD_DECRYPTION_ERROR(false, 4012, "비밀번호 복호화에 실패하였습니다.", HttpStatus.INTERNAL_SERVER_ERROR),

    /**
     * 5000 : 권한 오류
     */
    UPDATE_AUTHORIZED_ERROR(false, 50003, "해당 글에 대한 수정 및 삭제 권한이 없습니다.", HttpStatus.FORBIDDEN);

    private final boolean isSuccess;
    private final int code;
    private final String message;
    private final HttpStatus httpStatus;

    BaseResponseStatus(boolean isSuccess, int code, String message, HttpStatus httpStatus) {
        this.isSuccess = isSuccess;
        this.code = code;
        this.message = message;
        this.httpStatus = httpStatus;
    }
}
