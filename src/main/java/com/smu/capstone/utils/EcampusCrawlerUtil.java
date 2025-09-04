// src/main/java/com/smu/capstone/utils/EcampusCrawlerUtil.java
package com.smu.capstone.utils;

import com.smu.capstone.dto.AssignmentDTO;
import com.smu.capstone.dto.CourseDTO;
import com.smu.capstone.dto.UserDTO;
import org.apache.hc.client5.http.classic.methods.*;
import org.apache.hc.client5.http.entity.UrlEncodedFormEntity;
import org.apache.hc.client5.http.impl.classic.*;
import org.apache.hc.client5.http.protocol.HttpClientContext;
import org.apache.hc.core5.http.*;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.apache.hc.core5.http.message.BasicNameValuePair;
import org.jsoup.Jsoup;
import org.jsoup.nodes.*;
import org.jsoup.select.Elements;

import java.io.*;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class EcampusCrawlerUtil {

    // ====== (기존) 이캠퍼스 크롤링 상수 ======
    private static final String LOGIN_URL = "https://ecampus.smu.ac.kr/login/index.php";
    private static final String MAIN_URL  = "https://ecampus.smu.ac.kr/index.php";
    private static final String ASSIGN_URL_TEMPLATE = "https://ecampus.smu.ac.kr/mod/assign/index.php?id=%s";

    // ====== (신규) 포털 SSO 상수 ======
    private static final String LOGIN_PORTAL_URL = "https://smsso.smu.ac.kr/svc/tk/Auth.do?ac=Y&ifa=N&id=portal&";
    private static final String MAIN_PORTAL_URL  = "https://portal.smu.ac.kr/p/S00/";

    private static final String UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64)";
    private static final int    AUTO_SUBMIT_MAX_HOPS = 5;

    // =========================
    // (기존) 이캠퍼스 수집 메서드
    // =========================
    public static List<CourseDTO> collect(String username, String password) throws Exception {
        List<CourseDTO> courses = new ArrayList<>();

        try (CloseableHttpClient httpClient = HttpClients.createDefault()) {
            HttpClientContext context = HttpClientContext.create();

            // 1) 로그인 (이캠퍼스)
            HttpPost loginPost = new HttpPost(LOGIN_URL);
            List<NameValuePair> params = Arrays.asList(
                    new BasicNameValuePair("username", username),
                    new BasicNameValuePair("password", password)
            );
            loginPost.setEntity(new UrlEncodedFormEntity(params));
            try (ClassicHttpResponse loginResponse = httpClient.executeOpen(null, loginPost, context)) {
                EntityUtils.consumeQuietly(loginResponse.getEntity());
            }

            // 2) 메인 페이지
            HttpGet getMain = new HttpGet(MAIN_URL);
            try (ClassicHttpResponse response = httpClient.executeOpen(null, getMain, context)) {
                String html = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
                Document doc = Jsoup.parse(html);
                Elements courseBoxes = doc.select(".course_box");

                for (Element box : courseBoxes) {
                    Element linkTag = box.selectFirst("a.course_link");
                    Element titleTag = box.selectFirst("h3");
                    Element professorTag = box.selectFirst("p.prof");
                    if (linkTag == null || titleTag == null) continue;

                    String courseTitle = titleTag.text().trim();
                    String courseLink = linkTag.attr("href").trim();
                    String professor  = professorTag != null ? professorTag.text().trim() : "";

                    CourseDTO course = new CourseDTO(courseTitle, professor, courseLink);

                    // 3) 과제 테이블 파싱
                    Matcher matcher = Pattern.compile("id=(\\d+)").matcher(courseLink);
                    if (matcher.find()) {
                        String courseId = matcher.group(1);
                        String assignUrl = String.format(ASSIGN_URL_TEMPLATE, courseId);
                        HttpGet getAssign = new HttpGet(assignUrl);

                        try (ClassicHttpResponse assignResp = httpClient.executeOpen(null, getAssign, context)) {
                            String assignHtml = EntityUtils.toString(assignResp.getEntity(), StandardCharsets.UTF_8);
                            Document assignDoc = Jsoup.parse(assignHtml);
                            Elements rows = assignDoc.select("table.generaltable tbody tr");

                            if (!rows.isEmpty()) {
                                List<AssignmentDTO> assigns = new ArrayList<>();
                                for (Element row : rows) {
                                    String name = Optional.ofNullable(row.selectFirst("td.c1 a"))
                                            .map(Element::text).orElse("과제명 없음").trim();
                                    String due = Optional.ofNullable(row.selectFirst("td.c2"))
                                            .map(Element::text).orElse("종료일시 없음").trim();
                                    String status = Optional.ofNullable(row.selectFirst("td.c3"))
                                            .map(Element::text).orElse("제출여부 없음").trim();
                                    assigns.add(new AssignmentDTO(name, due, status));
                                }
                                course.setAssignments(assigns);
                            }
                        }
                    }
                    courses.add(course);
                }
            }
        }
        return courses;
    }

    // =========================
    // (기존) 파일로 저장 실행
    // =========================
    public static void runCrawler(String username, String password) throws Exception {
        try (CloseableHttpClient httpClient = HttpClients.createDefault()) {
            HttpClientContext context = HttpClientContext.create();
            HttpPost loginPost = new HttpPost(LOGIN_URL);
            List<NameValuePair> params = Arrays.asList(
                    new BasicNameValuePair("username", username),
                    new BasicNameValuePair("password", password)
            );
            loginPost.setEntity(new UrlEncodedFormEntity(params));
            try (ClassicHttpResponse loginResponse = httpClient.executeOpen(null, loginPost, context)) {
                EntityUtils.consumeQuietly(loginResponse.getEntity());
            }

            HttpGet getMain = new HttpGet(MAIN_URL);
            try (ClassicHttpResponse response = httpClient.executeOpen(null, getMain, context)) {
                String html = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
                Document doc = Jsoup.parse(html);
                Elements courseBoxes = doc.select(".course_box");

                List<String> results = new ArrayList<>();

                for (Element box : courseBoxes) {
                    Element linkTag = box.selectFirst("a.course_link");
                    Element titleTag = box.selectFirst("h3");
                    Element professorTag = box.selectFirst("p.prof");

                    if (linkTag == null || titleTag == null) continue;

                    String courseTitle = titleTag.text().trim();
                    String courseLink  = linkTag.attr("href").trim();
                    String professor   = professorTag != null ? professorTag.text().trim() : "";

                    results.add(String.format("[과목명] %s\n[교수명] %s\n[링크] %s\n", courseTitle, professor, courseLink));

                    Matcher matcher = Pattern.compile("id=(\\d+)").matcher(courseLink);
                    if (matcher.find()) {
                        String courseId = matcher.group(1);
                        String assignUrl = String.format(ASSIGN_URL_TEMPLATE, courseId);
                        HttpGet getAssign = new HttpGet(assignUrl);

                        try (ClassicHttpResponse assignResp = httpClient.executeOpen(null, getAssign, context)) {
                            String assignHtml = EntityUtils.toString(assignResp.getEntity(), StandardCharsets.UTF_8);
                            Document assignDoc = Jsoup.parse(assignHtml);
                            Elements rows = assignDoc.select("table.generaltable tbody tr");

                            if (rows.isEmpty()) {
                                results.add("    - 과제가 없습니다.\n");
                            } else {
                                for (Element row : rows) {
                                    String name = Optional.ofNullable(row.selectFirst("td.c1 a"))
                                            .map(Element::text).orElse("과제명 없음").trim();
                                    String due = Optional.ofNullable(row.selectFirst("td.c2"))
                                            .map(Element::text).orElse("종료일시 없음").trim();
                                    String status = Optional.ofNullable(row.selectFirst("td.c3"))
                                            .map(Element::text).orElse("제출여부 없음").trim();

                                    results.add(String.format(
                                            "    - 과제명: %s\n      종료일시: %s\n      제출여부: %s\n",
                                            name, due, status
                                    ));
                                }
                            }
                        }
                    }
                    results.add("=".repeat(50));
                }

                try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(
                        new FileOutputStream("assignments_result.txt"), StandardCharsets.UTF_8))) {
                    for (String line : results) writer.write(line + "\n");
                }
                System.out.println("✅ 모든 결과가 'assignments_result.txt' 파일에 저장되었습니다!");
            }
        }
    }

    // ============================================================
    // (신규) PORTAL SSO: 로그인(버튼 폼) → auto-submit 추적 → 유저 정보 파싱
    // ============================================================

    /** 외부에서 호출할 API: 포털에서 유저 정보만 가져오기 */
    public static UserDTO.userInfoDTO fetchPortalUserInfo(String userId, String userPassword) throws Exception {
        UserDTO.userInfoDTO userInfo= fetchPortalUserInfo(userId, userPassword, false);
        System.out.println(userInfo.getUserId());
        System.out.println(userInfo.getMajor());
        System.out.println(userInfo.getUserName());
        System.out.println(userInfo.getProfileImg());
        return userInfo;
    }

    /** 디버깅 HTML 덤프 옵션 포함 오버로드 */
    public static UserDTO.userInfoDTO fetchPortalUserInfo(String userId, String userPassword, boolean dumpDebugHtml) throws Exception {
        try (CloseableHttpClient http = HttpClients.createDefault()) {
            HttpClientContext ctx = HttpClientContext.create();

            // 1) 로그인 폼 GET → 즉시 문자열로 소비
            String loginHtml;
            try (ClassicHttpResponse r = http.executeOpen(null, new HttpGetWithUA(LOGIN_PORTAL_URL), ctx)) {
                ensure2xx(r, "Login page GET");
                loginHtml = EntityUtils.toString(r.getEntity(), StandardCharsets.UTF_8);
            }
            if (dumpDebugHtml) dump("debug_login_get.html", loginHtml);

            // 2) .mt40 > .btn_login 소속 form에서 hidden 포함 수집
            FormData formData = collectFormFieldsFromLoginButton(loginHtml, LOGIN_PORTAL_URL);

            // 3) user_id / user_password 주입
            Map<String, String> filled = new LinkedHashMap<>(formData.fields());
            filled.put("user_id", userId);
            filled.put("user_password", userPassword);

            // 4) 로그인 POST → 즉시 문자열로 소비
            String postHtml;
            String postUrl = formData.actionUrl();
            HttpPost post = new HttpPost(postUrl);
            post.addHeader(HttpHeaders.USER_AGENT, UA);
            post.addHeader(HttpHeaders.REFERER, LOGIN_PORTAL_URL);
            post.addHeader(HttpHeaders.CONTENT_TYPE, "application/x-www-form-urlencoded");
            List<NameValuePair> nvps = new ArrayList<>();
            for (Map.Entry<String, String> e : filled.entrySet()) {
                nvps.add(new BasicNameValuePair(e.getKey(), e.getValue()));
            }
            post.setEntity(new UrlEncodedFormEntity(nvps, StandardCharsets.UTF_8));
            try (ClassicHttpResponse r = http.executeOpen(null, post, ctx)) {
                ensureOkOrRedirect(r, "Login POST");
                postHtml = EntityUtils.toString(r.getEntity(), StandardCharsets.UTF_8);
            }
            if (dumpDebugHtml) dump("debug_login_post.html", postHtml);

            // 4-1) 자동 제출 폼을 끝까지 추적
            Page lastPage = new Page(postHtml, postUrl);
            lastPage = chaseAutoSubmits(http, ctx, lastPage, dumpDebugHtml);

            // (선 요청 페이지에서 이미 유저 정보가 보이는 경우가 있음)
            Map<String, String> user = parsePortalUser(lastPage.html());

            // 5) 메인 포털 페이지 접근 → 자동 제출이면 다시 끝까지 추적
            String mainHtml = null;
            try (ClassicHttpResponse r = http.executeOpen(null, new HttpGetWithUA(MAIN_PORTAL_URL), ctx)) {
                if (r.getCode() == 200) {
                    mainHtml = EntityUtils.toString(r.getEntity(), StandardCharsets.UTF_8);
                }
            }
            if (dumpDebugHtml && mainHtml != null) dump("debug_main_get.html", mainHtml);

            if (mainHtml != null) {
                Page mainPage = new Page(mainHtml, MAIN_PORTAL_URL);
                // 메인 응답이 자동제출 폼이면 끝까지 추적
                if (Jsoup.parse(mainPage.html(), mainPage.url()).selectFirst("form") != null) {
                    mainPage = chaseAutoSubmits(http, ctx, mainPage, dumpDebugHtml);
                }
                Map<String, String> fromMain = parsePortalUser(mainPage.html());
                if (!isUserEmpty(fromMain)) {
                    user = fromMain;
                }
            }

            // 마지막 보루: 그래도 비어있으면 lastPage에서 재시도
            if (isUserEmpty(user)) {
                if (dumpDebugHtml) dump("debug_main_parsed.html", lastPage.html());
                user = parsePortalUser(lastPage.html());
            }
            if (isUserEmpty(user)) {
                throw new IllegalStateException("Could not parse user info; possibly still on an intermediate page.");
            }

            // 프로필 이미지 절대 URL 보정
            if (user.get("profileImg") != null && !user.get("profileImg").isBlank()) {
                String abs = URI.create(MAIN_PORTAL_URL).resolve(user.get("profileImg")).toString();
                user.put("profileImg", abs);
            }

            return new UserDTO.userInfoDTO(
                    user.get("userId"),
                    user.get("userName"),
                    user.get("major"),
                    user.get("profileImg")
            );
        }
    }


    // =========================
    // Helpers (PORTAL)
    // =========================
    /** 자동제출 폼을 끝까지 따라가 최종 Page를 반환 */
    private static Page chaseAutoSubmits(
            CloseableHttpClient http,
            HttpClientContext ctx,
            Page start,
            boolean dumpDebugHtml
    ) throws IOException {
        Page cur = start;
        for (int i = 0; i < AUTO_SUBMIT_MAX_HOPS; i++) {
            Page next = followAutoSubmit(http, ctx, cur, dumpDebugHtml);
            if (next == null) return cur;   // 더 이상 auto-submit 없음 → 최종
            cur = next;                     // 다음 hop 계속
        }
        return cur; // hop 초과 시 현재 페이지 반환
    }
    /** user 맵이 비어있거나 userId/userName 둘 다 없는 경우 true */
    private static boolean isUserEmpty(Map<String, String> user) {
        if (user == null || user.isEmpty()) return true;
        String uid = user.get("userId");
        String uname = user.get("userName");
        return (uid == null || uid.isBlank()) && (uname == null || uname.isBlank());
    }

    /** .mt40 > .btn_login 버튼의 소속 form에서 action과 모든 input[name]을 수집 */
    private static FormData collectFormFieldsFromLoginButton(String loginHtml, String baseUrl) {
        Document doc = Jsoup.parse(loginHtml, baseUrl);

        Element btn = doc.selectFirst(".mt40 > .btn_login");
        Element form;
        if (btn == null) {
            form = doc.selectFirst("form");
            if (form == null) throw new IllegalStateException("Login button and form not found on the login page.");
        } else {
            form = btn.closest("form");
            if (form == null) throw new IllegalStateException("Form for login button not found.");
        }

        Map<String, String> fields = new LinkedHashMap<>();
        for (Element inp : form.select("input[name]")) {
            String name = inp.attr("name");
            String value = inp.hasAttr("value") ? inp.attr("value") : "";
            fields.put(name, value);
        }

        String action = form.hasAttr("action") ? form.attr("action") : baseUrl;
        String actionUrl = URI.create(baseUrl).resolve(action).toString();
        return new FormData(actionUrl, fields);
    }

    private static Page followAutoSubmit(
            CloseableHttpClient http, HttpClientContext ctx,
            Page startPage, boolean dumpDebugHtml
    ) throws IOException {
        Page current = startPage;

        Document doc = Jsoup.parse(current.html(), current.url());
        Element form = doc.selectFirst("form");
        if (form == null) return null;

        String method = form.hasAttr("method") ? form.attr("method").toLowerCase() : "post";
        String action = form.hasAttr("action") ? form.attr("action") : current.url();
        String actionUrl = URI.create(current.url()).resolve(action).toString();

        List<NameValuePair> nvps = new ArrayList<>();
        for (Element inp : form.select("input[name]")) {
            nvps.add(new BasicNameValuePair(inp.attr("name"),
                    inp.hasAttr("value") ? inp.attr("value") : ""));
        }

        String nextHtml;
        int code;

        if ("get".equals(method)) {
            String uri = actionUrl + buildQuery(nvps);
            HttpGet get = new HttpGet(uri);
            get.addHeader(HttpHeaders.USER_AGENT, UA);
            get.addHeader(HttpHeaders.REFERER, current.url()); // ★ Referer 추가
            try (ClassicHttpResponse r = http.executeOpen(null, get, ctx)) {
                code = r.getCode();
                nextHtml = EntityUtils.toString(r.getEntity(), StandardCharsets.UTF_8);
            } catch (ParseException e) {
                throw new RuntimeException(e);
            }
        } else {
            HttpPost post = new HttpPost(actionUrl);
            post.addHeader(HttpHeaders.USER_AGENT, UA);
            post.addHeader(HttpHeaders.REFERER, current.url()); // ★ Referer 추가
            post.addHeader(HttpHeaders.CONTENT_TYPE, "application/x-www-form-urlencoded");
            post.setEntity(new UrlEncodedFormEntity(nvps, StandardCharsets.UTF_8));
            try (ClassicHttpResponse r = http.executeOpen(null, post, ctx)) {
                code = r.getCode();
                nextHtml = EntityUtils.toString(r.getEntity(), StandardCharsets.UTF_8);
            } catch (ParseException e) {
                throw new RuntimeException(e);
            }
        }

        if (dumpDebugHtml) dump("debug_auto_submit_hop.html", nextHtml);
        // 200/302/303 외 응답이어도 일단 받은 페이지 반환해서 상위에서 판단
        return new Page(nextHtml, actionUrl);
    }



    /** 메인(포털) HTML에서 유저 정보 파싱 */
    private static Map<String, String> parsePortalUser(String html) {
        Document doc = Jsoup.parse(html);
        Map<String, String> out = new HashMap<>();

        // 이름
        Element nameEl = doc.selectFirst("li.name");
        if (nameEl != null) {
            String t = nameEl.text().trim();
            int idx = t.indexOf("님");
            out.put("userName", idx >= 0 ? t.substring(0, idx).trim() : t);
        }

        // 전공/학번
        Element majorEl = doc.selectFirst("li.major");
        if (majorEl != null) {
            out.put("major", majorEl.text().trim());
            String uid = majorEl.hasAttr("data-uid") ? majorEl.attr("data-uid").trim() : null;
            if (uid != null && !uid.isBlank()) out.put("userId", uid);
        }

        // 프로필 이미지
        Element imgEl = doc.selectFirst("p.user img");
        if (imgEl != null && imgEl.hasAttr("src")) {
            out.put("profileImg", imgEl.attr("src").trim());
        }

        return out;
    }

    // =========================
    // 공통 유틸
    // =========================

    private static void ensure2xx(ClassicHttpResponse r, String label) {
        int code = r.getCode();
        if (code < 200 || code >= 300) {
            throw new IllegalStateException(label + " failed: HTTP " + code);
        }
    }

    private static void ensureOkOrRedirect(ClassicHttpResponse r, String label) {
        int code = r.getCode();
        if (!(code == 200 || code == 302 || code == 303)) {
            throw new IllegalStateException(label + " failed: HTTP " + code);
        }
    }

    private static String buildQuery(List<NameValuePair> nvps) {
        if (nvps == null || nvps.isEmpty()) return "";
        StringBuilder sb = new StringBuilder("?");
        for (int i = 0; i < nvps.size(); i++) {
            NameValuePair p = nvps.get(i);
            sb.append(urlEncode(p.getName())).append("=").append(urlEncode(p.getValue()));
            if (i + 1 < nvps.size()) sb.append("&");
        }
        return sb.toString();
    }

    private static String urlEncode(String s) {
        try {
            return java.net.URLEncoder.encode(s, StandardCharsets.UTF_8);
        } catch (Exception e) {
            return s;
        }
    }

    private static void dump(String filename, String html) {
        try (Writer w = new OutputStreamWriter(new FileOutputStream(filename), StandardCharsets.UTF_8)) {
            w.write(html);
        } catch (Exception ignore) {}
    }

    // 내부 전달용 모델 (응답 객체를 넘기지 않고 문자열/URL만 보관)
    private record Page(String html, String url) {}
    private record FormData(String actionUrl, Map<String, String> fields) {}

    // UA 포함 GET
    private static final class HttpGetWithUA extends HttpGet {
        public HttpGetWithUA(String uri) {
            super(uri);
            addHeader(HttpHeaders.USER_AGENT, UA);
        }
    }
}
