package com.smu.capstone.utils;

import com.smu.capstone.dto.UserDTO;
import okhttp3.*;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.io.IOException;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.*;

/**
 * SMU 포털 로그인 및 사용자 정보 추출 클래스
 * Python의 login_and_fetch_user_info 함수와 동등한 기능 제공
 */
public class EcampusInfoUtil {

    // 사이트별 설정 (Python 코드의 상수들과 동일)
    private static final String LOGIN_PAGE_URL = "https://smsso.smu.ac.kr/svc/tk/Auth.do?ac=Y&ifa=N&id=portal&";
    private static final String MAIN_URL = "https://portal.smu.ac.kr/p/S00/";

    private static final String USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64)";
    private static final int MAX_AUTO_SUBMIT_HOPS = 5;
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(20);

    private final OkHttpClient httpClient;
    private final CookieJar cookieJar;

    public EcampusInfoUtil() {
        // 간단한 쿠키 구현 (호스트별 저장)
        this.cookieJar = new CookieJar() {
            private final Map<String, List<Cookie>> cookieStore = new HashMap<>();

            @Override
            public void saveFromResponse(HttpUrl url, List<Cookie> cookies) {
                String domain = url.host();
                List<Cookie> existingCookies = cookieStore.get(domain);
                if (existingCookies == null) {
                    existingCookies = new ArrayList<>();
                    cookieStore.put(domain, existingCookies);
                }

                // 기존 쿠키 업데이트 (같은 이름의 쿠키 교체)
                for (Cookie newCookie : cookies) {
                    existingCookies.removeIf(c -> c.name().equals(newCookie.name()));
                    existingCookies.add(newCookie);
                }
            }

            @Override
            public List<Cookie> loadForRequest(HttpUrl url) {
                String domain = url.host();
                List<Cookie> cookies = cookieStore.get(domain);
                if (cookies == null) {
                    return new ArrayList<>();
                }

                // 만료되지 않은 쿠키만 반환
                long now = System.currentTimeMillis();
                return cookies.stream()
                        .filter(cookie -> cookie.expiresAt() > now)
                        .collect(java.util.stream.Collectors.toList());
            }
        };

        this.httpClient = new OkHttpClient.Builder()
                .cookieJar(cookieJar)
                .connectTimeout(REQUEST_TIMEOUT)
                .readTimeout(REQUEST_TIMEOUT)
                .writeTimeout(REQUEST_TIMEOUT)
                .followRedirects(true)
                .build();
    }

    /**
     * 메인 로그인 및 사용자 정보 추출 메소드
     * Python의 login_and_fetch_user_info 함수와 동일한 기능
     */
    public UserDTO.UserInfo loginAndFetchUserInfo(String userId, String password,
                                                  boolean wantImgBase64, boolean dumpDebugHtml)
            throws LoginException, IOException {

        // 1) 로그인 페이지 GET
        Request loginGetRequest = new Request.Builder()
                .url(LOGIN_PAGE_URL)
                .header("User-Agent", USER_AGENT)
                .build();

        try (Response loginResponse = httpClient.newCall(loginGetRequest).execute()) {
            if (!loginResponse.isSuccessful()) {
                throw new LoginException("Login page GET failed: HTTP " + loginResponse.code());
            }

            byte[] loginHtmlBytes = loginResponse.body().bytes();
            String loginHtml = new String(loginHtmlBytes);

            if (dumpDebugHtml) {
                dumpHtml("debug_login_get.html", loginHtmlBytes);
            }

            // 2) 버튼 소속 form 기준으로 파라미터 수집
            Map<String, String> formParams = collectFormFieldsFromLoginButton(loginHtml, LOGIN_PAGE_URL);

            // 3) 자격증명 채움
            Map<String, String> filledParams = fillCredentials(formParams, userId, password);
            String actionUrl = filledParams.remove("__action__");

            // 4) 로그인 POST (버튼 클릭과 동일)
            FormBody.Builder formBuilder = new FormBody.Builder();
            for (Map.Entry<String, String> entry : filledParams.entrySet()) {
                formBuilder.add(entry.getKey(), entry.getValue());
            }

            Request loginPostRequest = new Request.Builder()
                    .url(actionUrl != null ? actionUrl : LOGIN_PAGE_URL)
                    .header("User-Agent", USER_AGENT)
                    .header("Referer", LOGIN_PAGE_URL)
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .post(formBuilder.build())
                    .build();

            try (Response postResponse = httpClient.newCall(loginPostRequest).execute()) {
                if (!postResponse.isSuccessful() && postResponse.code() != 302 && postResponse.code() != 303) {
                    throw new LoginException("Login failed: HTTP " + postResponse.code());
                }

                byte[] postHtmlBytes = postResponse.body().bytes();
                String postHtml = new String(postHtmlBytes);
                String postUrl = postResponse.request().url().toString();

                if (dumpDebugHtml) {
                    dumpHtml("debug_login_post.html", postHtmlBytes);
                }

                // 4-1) 중간 auto-submit 폼 따라가기
                Response autoResponse = followAutoSubmit(postHtml, postUrl);
                Response lastResponse = (autoResponse != null) ? autoResponse : postResponse;

                // 5) 메인 페이지 접근
                Request mainRequest = new Request.Builder()
                        .url(MAIN_URL)
                        .header("User-Agent", USER_AGENT)
                        .build();

                try (Response mainResponse = httpClient.newCall(mainRequest).execute()) {
                    byte[] mainHtmlBytes = null;
                    String mainHtml = "";

                    if (mainResponse.body() != null) {
                        mainHtmlBytes = mainResponse.body().bytes();
                        mainHtml = new String(mainHtmlBytes);

                        if (dumpDebugHtml) {
                            dumpHtml("debug_main_get.html", mainHtmlBytes);
                        }
                    }
                    UserDTO.UserInfo userInfo = new UserDTO.UserInfo();

                    // 우선 메인 페이지에서 파싱 시도
                    if (mainResponse.isSuccessful()) {
                        userInfo = parseUserInfo(mainHtml);
                    }

                    // 실패 시 직전 응답에서도 파싱 시도
                    if ((userInfo.getUserId() == null || userInfo.getUserId().isEmpty()) &&
                            (userInfo.getUserName() == null || userInfo.getUserName().isEmpty())) {
                        // postHtml을 재사용 (이미 읽어둔 것)
                        userInfo = parseUserInfo(postHtml);

                        if (dumpDebugHtml &&
                                (userInfo.getUserId() == null || userInfo.getUserId().isEmpty()) &&
                                (userInfo.getUserName() == null || userInfo.getUserName().isEmpty())) {
                            dumpHtml("debug_main_parsed.html", postHtml.getBytes());
                        }
                    }

                    if ((userInfo.getUserId() == null || userInfo.getUserId().isEmpty()) &&
                            (userInfo.getUserName() == null || userInfo.getUserName().isEmpty())) {
                        throw new LoginException("Could not parse user info; possibly not logged in.");
                    }

                    // 절대 URL 보정
                    if (userInfo.getProfileImg() != null && !userInfo.getProfileImg().isEmpty()) {
                        userInfo.setProfileImg(resolveUrl(MAIN_URL, userInfo.getProfileImg()));
                    }

                    // (옵션) 이미지 Base64
                    if (wantImgBase64 && userInfo.getProfileImg() != null && !userInfo.getProfileImg().isEmpty()) {
                        userInfo.setProfileImgBase64(fetchImageBase64(userInfo.getProfileImg()));
                    }

                    return userInfo;
                } finally {
                    if (lastResponse != postResponse) {
                        lastResponse.close();
                    }
                }
            }
        }
    }

    /**
     * HTML에서 디버그 파일 저장
     * Python의 _dump 함수와 동일
     */
    private void dumpHtml(String filename, byte[] content) {
        try {
            Path path = Paths.get(filename);
            Files.write(path, content);
        } catch (IOException e) {
            // 무시 (Python 코드와 동일)
        }
    }

    /**
     * 상대 URL을 절대 URL로 변환
     * Python의 urljoin과 동일한 기능
     */
    private String resolveUrl(String baseUrl, String relativeUrl) {
        try {
            URL base = new URL(baseUrl);
            URL resolved = new URL(base, relativeUrl);
            return resolved.toString();
        } catch (Exception e) {
            return relativeUrl; // 실패 시 원본 반환
        }
    }

    /**
     * .mt40 > .btn_login 버튼을 기준으로 같은 폼을 찾아서 해당 form의 action과 모든 input[name]을 수집
     * Python의 _collect_form_fields_from_login_button 함수와 동일
     */
    private Map<String, String> collectFormFieldsFromLoginButton(String loginHtml, String baseUrl)
            throws LoginException {
        Document doc = Jsoup.parse(loginHtml);

        // 로그인 버튼 찾기
        Element btn = doc.selectFirst(".mt40 > .btn_login");
        Element form;

        if (btn == null) {
            // 버튼을 못 찾으면 가장 첫 form을 fallback으로 사용
            form = doc.selectFirst("form");
            if (form == null) {
                throw new LoginException("Login button and form not found on the login page.");
            }
        } else {
            form = btn.closest("form");
            if (form == null) {
                throw new LoginException("Form for login button not found.");
            }
        }

        Map<String, String> fields = new HashMap<>();
        Elements inputs = form.select("input[name]");
        for (Element input : inputs) {
            String name = input.attr("name");
            String value = input.attr("value");
            fields.put(name, value != null ? value : "");
        }

        // form action 절대경로화
        String action = form.attr("action");
        if (action.isEmpty()) {
            action = baseUrl;
        }
        String actionUrl = resolveUrl(baseUrl, action);
        fields.put("__action__", actionUrl);

        return fields;
    }

    /**
     * 로그인 폼의 user_id / user_password 필드에 값을 채워서 반환
     * Python의 _fill_credentials 함수와 동일
     */
    private Map<String, String> fillCredentials(Map<String, String> params, String userId, String userPw) {
        Map<String, String> p = new HashMap<>(params);
        String actionUrl = p.remove("__action__");

        // 명시적으로 해당 필드 사용
        p.put("user_id", userId);
        p.put("user_password", userPw);

        p.put("__action__", actionUrl);
        return p;
    }

    /**
     * window.onload로 form.submit() 되는 중간 페이지를 수동으로 따라감
     * Python의 follow_auto_submit 함수와 동일
     */
    private Response followAutoSubmit(String html, String baseUrl) throws IOException {
        String currentHtml = html;
        String currentUrl = baseUrl;
        Response lastResponse = null;

        for (int i = 0; i < MAX_AUTO_SUBMIT_HOPS; i++) {
            Document doc = Jsoup.parse(currentHtml);
            Element form = doc.selectFirst("form");
            if (form == null) {
                return lastResponse; // 더 이상 auto-submit 폼 없음, 마지막 응답 반환
            }

            String method = form.attr("method");
            if (method.isEmpty()) method = "post";
            method = method.toLowerCase();

            String action = form.attr("action");
            if (action.isEmpty()) action = currentUrl;
            String actionUrl = resolveUrl(currentUrl, action);

            Map<String, String> data = new HashMap<>();
            Elements inputs = form.select("input[name]");
            for (Element input : inputs) {
                String name = input.attr("name");
                String value = input.attr("value");
                data.put(name, value != null ? value : "");
            }

            Request request;
            if ("get".equals(method)) {
                HttpUrl.Builder urlBuilder = HttpUrl.parse(actionUrl).newBuilder();
                for (Map.Entry<String, String> entry : data.entrySet()) {
                    urlBuilder.addQueryParameter(entry.getKey(), entry.getValue());
                }
                request = new Request.Builder()
                        .url(urlBuilder.build())
                        .header("User-Agent", USER_AGENT)
                        .build();
            } else {
                FormBody.Builder formBuilder = new FormBody.Builder();
                for (Map.Entry<String, String> entry : data.entrySet()) {
                    formBuilder.add(entry.getKey(), entry.getValue());
                }
                request = new Request.Builder()
                        .url(actionUrl)
                        .header("User-Agent", USER_AGENT)
                        .post(formBuilder.build())
                        .build();
            }

            // 이전 응답 정리
            if (lastResponse != null) {
                lastResponse.close();
            }

            lastResponse = httpClient.newCall(request).execute();

            if (lastResponse.code() != 200 && lastResponse.code() != 302 && lastResponse.code() != 303) {
                return lastResponse; // 비표준이면 여기서 종료
            }

            // 다음 hop 준비
            currentUrl = lastResponse.request().url().toString();
            if (lastResponse.body() != null) {
                currentHtml = new String(lastResponse.body().bytes());
            }
        }

        return lastResponse; // hop 초과시 마지막 응답 반환
    }

    /**
     * 메인(포털) 페이지 HTML에서 userId, userName, major, profileImg 파싱
     * Python의 _parse_user_info 함수와 동일
     */
    private UserDTO.UserInfo parseUserInfo(String html) {
        Document doc = Jsoup.parse(html);
        UserDTO.UserInfo userInfo = new UserDTO.UserInfo();

        // 이름
        Element nameEl = doc.selectFirst("li.name");
        if (nameEl != null && !nameEl.text().trim().isEmpty()) {
            String userName = nameEl.text().trim();
            if (userName.endsWith("님")) {
                userName = userName.substring(0, userName.length() - 1).trim();
            }
            userInfo.setUserName(userName);
        }

        // 전공/학번
        Element majorEl = doc.selectFirst("li.major");
        if (majorEl != null) {
            userInfo.setMajor(majorEl.text().trim());
            String userId = majorEl.attr("data-uid");
            if (!userId.isEmpty()) {
                userInfo.setUserId(userId.trim());
            }
        }

        // 프로필 이미지
        Element imgEl = doc.selectFirst("p.user img");
        if (imgEl != null && imgEl.hasAttr("src")) {
            String profileImg = imgEl.attr("src").trim();
            if (!profileImg.isEmpty()) {
                userInfo.setProfileImg(profileImg);
            }
        }

        return userInfo;
    }

    /**
     * 프로필 이미지를 가져와 Base64 문자열로 반환. 실패 시 null
     * Python의 _fetch_image_base64 함수와 동일
     */
    private String fetchImageBase64(String imgUrl) {
        try {
            Request request = new Request.Builder()
                    .url(imgUrl)
                    .header("User-Agent", USER_AGENT)
                    .build();

            try (Response response = httpClient.newCall(request).execute()) {
                if (response.isSuccessful() && response.body() != null) {
                    byte[] imageBytes = response.body().bytes();
                    return Base64.getEncoder().encodeToString(imageBytes);
                }
            }
        } catch (Exception e) {
            // 무시하고 null 반환
        }
        return null;
    }

    public void close() {
        // OkHttpClient 리소스 정리
        httpClient.dispatcher().executorService().shutdown();
        httpClient.connectionPool().evictAll();
    }
}
