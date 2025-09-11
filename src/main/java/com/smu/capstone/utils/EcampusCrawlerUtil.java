//// src/main/java/com/smu/capstone/utils/EcampusCrawlerUtil.java
//package com.smu.capstone.utils;
//
//import com.smu.capstone.dto.AssignmentDTO;
//import com.smu.capstone.dto.CourseDTO;
//import com.smu.capstone.dto.UserDTO;
//import org.apache.hc.client5.http.classic.methods.*;
//import org.apache.hc.client5.http.entity.UrlEncodedFormEntity;
//import org.apache.hc.client5.http.impl.classic.*;
//import org.apache.hc.client5.http.protocol.HttpClientContext;
//import org.apache.hc.core5.http.*;
//import org.apache.hc.core5.http.io.entity.EntityUtils;
//import org.apache.hc.core5.http.message.BasicNameValuePair;
//import org.jsoup.Jsoup;
//import org.jsoup.nodes.*;
//import org.jsoup.select.Elements;
//
//import java.io.*;
//import java.net.URI;
//import java.nio.charset.StandardCharsets;
//import java.util.*;
//import java.util.regex.Matcher;
//import java.util.regex.Pattern;
//
//public class EcampusCrawlerUtil {
//
//    // ====== (기존) 이캠퍼스 크롤링 상수 ======
//    private static final String LOGIN_URL = "https://ecampus.smu.ac.kr/login/index.php";
//    private static final String MAIN_URL  = "https://ecampus.smu.ac.kr/index.php";
//    private static final String ASSIGN_URL_TEMPLATE = "https://ecampus.smu.ac.kr/mod/assign/index.php?id=%s";
//
//    // ====== (신규) 포털 SSO 상수 ======
//    private static final String LOGIN_PORTAL_URL = "https://smsso.smu.ac.kr/svc/tk/Auth.do?ac=Y&ifa=N&id=portal&";
//    private static final String MAIN_PORTAL_URL  = "https://portal.smu.ac.kr/p/S00/";
//
//    private static final String UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64)";
//    private static final int    AUTO_SUBMIT_MAX_HOPS = 5;
//
//    // =========================
//    // (기존) 이캠퍼스 수집 메서드
//    // =========================
//    public static List<CourseDTO> collect(String username, String password) throws Exception {
//        List<CourseDTO> courses = new ArrayList<>();
//
//        try (CloseableHttpClient httpClient = HttpClients.createDefault()) {
//            HttpClientContext context = HttpClientContext.create();
//
//            // 1) 로그인 (이캠퍼스)
//            HttpPost loginPost = new HttpPost(LOGIN_URL);
//            List<NameValuePair> params = Arrays.asList(
//                    new BasicNameValuePair("username", username),
//                    new BasicNameValuePair("password", password)
//            );
//            loginPost.setEntity(new UrlEncodedFormEntity(params));
//            try (ClassicHttpResponse loginResponse = httpClient.executeOpen(null, loginPost, context)) {
//                EntityUtils.consumeQuietly(loginResponse.getEntity());
//            }
//
//            // 2) 메인 페이지
//            HttpGet getMain = new HttpGet(MAIN_URL);
//            try (ClassicHttpResponse response = httpClient.executeOpen(null, getMain, context)) {
//                String html = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
//                Document doc = Jsoup.parse(html);
//                Elements courseBoxes = doc.select(".course_box");
//
//                for (Element box : courseBoxes) {
//                    Element linkTag = box.selectFirst("a.course_link");
//                    Element titleTag = box.selectFirst("h3");
//                    Element professorTag = box.selectFirst("p.prof");
//                    if (linkTag == null || titleTag == null) continue;
//
//                    String courseTitle = titleTag.text().trim();
//                    String courseLink = linkTag.attr("href").trim();
//                    String professor  = professorTag != null ? professorTag.text().trim() : "";
//
//                    CourseDTO course = new CourseDTO(courseTitle, professor, courseLink);
//
//                    // 3) 과제 테이블 파싱
//                    Matcher matcher = Pattern.compile("id=(\\d+)").matcher(courseLink);
//                    if (matcher.find()) {
//                        String courseId = matcher.group(1);
//                        String assignUrl = String.format(ASSIGN_URL_TEMPLATE, courseId);
//                        HttpGet getAssign = new HttpGet(assignUrl);
//
//                        try (ClassicHttpResponse assignResp = httpClient.executeOpen(null, getAssign, context)) {
//                            String assignHtml = EntityUtils.toString(assignResp.getEntity(), StandardCharsets.UTF_8);
//                            Document assignDoc = Jsoup.parse(assignHtml);
//                            Elements rows = assignDoc.select("table.generaltable tbody tr");
//
//                            if (!rows.isEmpty()) {
//                                List<AssignmentDTO> assigns = new ArrayList<>();
//                                for (Element row : rows) {
//                                    String name = Optional.ofNullable(row.selectFirst("td.c1 a"))
//                                            .map(Element::text).orElse("과제명 없음").trim();
//                                    String due = Optional.ofNullable(row.selectFirst("td.c2"))
//                                            .map(Element::text).orElse("종료일시 없음").trim();
//                                    String status = Optional.ofNullable(row.selectFirst("td.c3"))
//                                            .map(Element::text).orElse("제출여부 없음").trim();
//                                    assigns.add(new AssignmentDTO(name, due, status));
//                                }
//                                course.setAssignments(assigns);
//                            }
//                        }
//                    }
//                    courses.add(course);
//                }
//            }
//        }
//        return courses;
//    }
//
//    // =========================
//    // (기존) 파일로 저장 실행
//    // =========================
//    public static void runCrawler(String username, String password) throws Exception {
//        try (CloseableHttpClient httpClient = HttpClients.createDefault()) {
//            HttpClientContext context = HttpClientContext.create();
//            HttpPost loginPost = new HttpPost(LOGIN_URL);
//            List<NameValuePair> params = Arrays.asList(
//                    new BasicNameValuePair("username", username),
//                    new BasicNameValuePair("password", password)
//            );
//            loginPost.setEntity(new UrlEncodedFormEntity(params));
//            try (ClassicHttpResponse loginResponse = httpClient.executeOpen(null, loginPost, context)) {
//                EntityUtils.consumeQuietly(loginResponse.getEntity());
//            }
//
//            HttpGet getMain = new HttpGet(MAIN_URL);
//            try (ClassicHttpResponse response = httpClient.executeOpen(null, getMain, context)) {
//                String html = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
//                Document doc = Jsoup.parse(html);
//                Elements courseBoxes = doc.select(".course_box");
//
//                List<String> results = new ArrayList<>();
//
//                for (Element box : courseBoxes) {
//                    Element linkTag = box.selectFirst("a.course_link");
//                    Element titleTag = box.selectFirst("h3");
//                    Element professorTag = box.selectFirst("p.prof");
//
//                    if (linkTag == null || titleTag == null) continue;
//
//                    String courseTitle = titleTag.text().trim();
//                    String courseLink  = linkTag.attr("href").trim();
//                    String professor   = professorTag != null ? professorTag.text().trim() : "";
//
//                    results.add(String.format("[과목명] %s\n[교수명] %s\n[링크] %s\n", courseTitle, professor, courseLink));
//
//                    Matcher matcher = Pattern.compile("id=(\\d+)").matcher(courseLink);
//                    if (matcher.find()) {
//                        String courseId = matcher.group(1);
//                        String assignUrl = String.format(ASSIGN_URL_TEMPLATE, courseId);
//                        HttpGet getAssign = new HttpGet(assignUrl);
//
//                        try (ClassicHttpResponse assignResp = httpClient.executeOpen(null, getAssign, context)) {
//                            String assignHtml = EntityUtils.toString(assignResp.getEntity(), StandardCharsets.UTF_8);
//                            Document assignDoc = Jsoup.parse(assignHtml);
//                            Elements rows = assignDoc.select("table.generaltable tbody tr");
//
//                            if (rows.isEmpty()) {
//                                results.add("    - 과제가 없습니다.\n");
//                            } else {
//                                for (Element row : rows) {
//                                    String name = Optional.ofNullable(row.selectFirst("td.c1 a"))
//                                            .map(Element::text).orElse("과제명 없음").trim();
//                                    String due = Optional.ofNullable(row.selectFirst("td.c2"))
//                                            .map(Element::text).orElse("종료일시 없음").trim();
//                                    String status = Optional.ofNullable(row.selectFirst("td.c3"))
//                                            .map(Element::text).orElse("제출여부 없음").trim();
//
//                                    results.add(String.format(
//                                            "    - 과제명: %s\n      종료일시: %s\n      제출여부: %s\n",
//                                            name, due, status
//                                    ));
//                                }
//                            }
//                        }
//                    }
//                    results.add("=".repeat(50));
//                }
//
//                try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(
//                        new FileOutputStream("assignments_result.txt"), StandardCharsets.UTF_8))) {
//                    for (String line : results) writer.write(line + "\n");
//                }
//                System.out.println("✅ 모든 결과가 'assignments_result.txt' 파일에 저장되었습니다!");
//            }
//        }
//    }
//
//    // ============================================================
//    // (신규) PORTAL SSO: 로그인(버튼 폼) → auto-submit 추적 → 유저 정보 파싱
//    // ============================================================
//
//
//
//
//}



// src/main/java/com/smu/capstone/utils/EcampusCrawlerUtil.java
package com.smu.capstone.utils;

import com.smu.capstone.dto.AssignmentDTO;
import com.smu.capstone.dto.CourseDTO;
import com.smu.capstone.dto.ProgressRowDTO;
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
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class EcampusCrawlerUtil {

    // ====== (기존) 이캠퍼스 크롤링 상수 ======
    private static final String LOGIN_URL = "https://ecampus.smu.ac.kr/login/index.php";
    private static final String MAIN_URL  = "https://ecampus.smu.ac.kr/index.php";
    private static final String ASSIGN_URL_TEMPLATE = "https://ecampus.smu.ac.kr/mod/assign/index.php?id=%s";

    // ====== (신규) 진도 현황 상수 ======
    private static final String PROGRESS_URL_TEMPLATE = "https://ecampus.smu.ac.kr/report/ubcompletion/user_progress.php?id=%s";

    // ====== (신규) 포털 SSO 상수 (미사용) ======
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

                        // 3-1) 과제 목록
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

                        List<ProgressRowDTO> progressRows = parseUserProgress(httpClient, context, courseId);
                        course.setProgressRows(progressRows);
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

                        // 과제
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

                        // (신규) 진도
                        List<ProgressRowDTO> progressRows = parseUserProgress(httpClient, context, courseId);
                        if (progressRows.isEmpty()) {
                            results.add("    - 진도 현황: 없음\n");
                        } else {
                            results.add("    - 진도 현황:");
                            for (ProgressRowDTO pr : progressRows) {
                                results.add(String.format(
                                        "      • [%s] %s | 요구: %s | 총학습: %s | 진도: %s",
                                        pr.week != null ? pr.week : "-",
                                        pr.title != null ? pr.title : "-",
                                        pr.requiredTimeText != null ? pr.requiredTimeText : "-",
                                        pr.totalTimeText != null ? pr.totalTimeText : "-",
                                        pr.progressPercent != null ? (pr.progressPercent + "%") : "-"
                                ));
                            }
                            results.add(""); // 개행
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
    // (신규) 진도 현황 파싱 로직
    // ============================================================
    private static List<ProgressRowDTO> parseUserProgress(CloseableHttpClient http, HttpClientContext ctx, String courseId) throws Exception {
        String url = String.format(PROGRESS_URL_TEMPLATE, courseId);
        HttpGet get = new HttpGet(url);
        get.addHeader("User-Agent", UA);

        try (ClassicHttpResponse resp = http.executeOpen(null, get, ctx)) {
            int code = resp.getCode();
            if (code < 200 || code >= 300) {
                EntityUtils.consumeQuietly(resp.getEntity());
                return Collections.emptyList();
            }
            String html = EntityUtils.toString(resp.getEntity(), StandardCharsets.UTF_8);
            return extractProgressRows(html);
        }
    }

    private static List<ProgressRowDTO> extractProgressRows(String html) {
        Document doc = Jsoup.parse(html);
        Element table = doc.selectFirst("table.user_progress");
        if (table == null) {
            // class가 조금 다를 가능성 대비: 테이블 헤더에 '강의 자료'가 있는 테이블 추정
            for (Element t : doc.select("table")) {
                String headText = t.selectFirst("thead") != null ? t.selectFirst("thead").text() : "";
                if (headText.contains("강의 자료") && headText.contains("총 학습시간") && headText.contains("진도율")) {
                    table = t;
                    break;
                }
            }
        }
        if (table == null) return Collections.emptyList();

        Element tbody = table.selectFirst("tbody");
        if (tbody == null) return Collections.emptyList();

        List<ProgressRowDTO> out = new ArrayList<>();
        String currentWeek = null;

        for (Element tr : tbody.select("> tr")) {
            Elements tds = tr.select("> td");
            if (tds.isEmpty()) continue;

            // 주(week) 갱신
            Element first = tds.get(0);
            Element section = first.selectFirst("div.sectiontitle");
            boolean hasWeekCell = section != null;
            if (hasWeekCell) {
                currentWeek = Optional.ofNullable(section.attr("data-original-title"))
                        .filter(s -> !s.isEmpty())
                        .orElse(section.text().trim());
            }

            int base = hasWeekCell ? 1 : 0; // 주 셀 유무에 따라 컬럼 오프셋

            // 칼럼 안전 접근
            Element lecTd   = getTd(tds, base);
            Element reqTd   = getTd(tds, base + 1);
            Element totalTd = getTd(tds, base + 2);
            Element progTd  = getTd(tds, base + 3);

            // 완전 빈 행(&nbsp;)은 스킵
            if (isEmptyCell(lecTd) && isEmptyCell(reqTd) && isEmptyCell(totalTd) && isEmptyCell(progTd)) {
                continue;
            }

            ProgressRowDTO row = new ProgressRowDTO();
            row.week = currentWeek;

            // 강의 자료(아이콘/공백 제거)
            if (lecTd != null) {
                row.title = lecTd.text().trim();
                if ("".equals(row.title) || "\u00a0".equals(row.title)) row.title = null;
            }

            // 출석인정 요구시간
            if (reqTd != null) {
                String txt = reqTd.text().trim();
                row.requiredTimeText = normalizeNullDash(txt);
                row.requiredTimeSec  = parseTimeToSeconds(row.requiredTimeText);
            }

            // 총 학습시간 (버튼/줄바꿈 → 첫 텍스트 노드만)
            if (totalTd != null) {
                String firstText = firstTextNode(totalTd);
                row.totalTimeText = normalizeNullDash(firstText);
                row.totalTimeSec  = parseTimeToSeconds(row.totalTimeText);
            }

            // 진도율
            if (progTd != null) {
                String p = progTd.text().trim();
                Matcher m = Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*%").matcher(p);
                row.progressPercent = m.find() ? Double.parseDouble(m.group(1)) : null;
            }

            // 최소 1개라도 값이 있으면 추가
            if (row.title != null || row.requiredTimeText != null || row.totalTimeText != null || row.progressPercent != null) {
                out.add(row);
            }
        }
        return out;
    }

    // ---------- helpers ----------
    private static Element getTd(Elements tds, int idx) {
        return idx >= 0 && idx < tds.size() ? tds.get(idx) : null;
    }

    private static boolean isEmptyCell(Element td) {
        if (td == null) return true;
        String txt = td.text().trim();
        return txt.isEmpty() || "-".equals(txt) || "\u00a0".equals(txt);
    }

    private static String normalizeNullDash(String s) {
        if (s == null) return null;
        String t = s.trim();
        if (t.isEmpty() || "-".equals(t) || "\u00a0".equals(t)) return null;
        return t;
    }

    /**
     * td 안에서 첫 번째 텍스트 노드만 추출 (버튼/자식 요소 텍스트 제외)
     */
    private static String firstTextNode(Element td) {
        if (td == null) return null;
        for (Node node : td.childNodes()) {
            if (node instanceof TextNode) {
                String s = ((TextNode) node).text().trim();
                if (!s.isEmpty()) return s;
            }
        }
        // fallback: 버튼 텍스트 제거
        String whole = td.text();
        whole = whole.replaceAll("\\b상세보기\\s*\\(\\d+\\)", "").trim();
        return whole.isEmpty() ? null : whole;
    }

    /**
     * "HH:MM:SS" 또는 "MM:SS" → 초 단위로 변환. 부적합/빈 값은 null
     */
    private static Integer parseTimeToSeconds(String t) {
        if (t == null) return null;
        String s = t.trim();
        if (s.isEmpty()) return null;
        String[] parts = s.split(":");
        if (parts.length < 2 || parts.length > 3) return null;
        try {
            if (parts.length == 2) {
                int mm = Integer.parseInt(parts[0]);
                int ss = Integer.parseInt(parts[1]);
                return mm * 60 + ss;
            } else {
                int hh = Integer.parseInt(parts[0]);
                int mm = Integer.parseInt(parts[1]);
                int ss = Integer.parseInt(parts[2]);
                return hh * 3600 + mm * 60 + ss;
            }
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // ============================================================
    // (신규) PORTAL SSO: 미구현 (자리만 유지)
    // ============================================================

}
