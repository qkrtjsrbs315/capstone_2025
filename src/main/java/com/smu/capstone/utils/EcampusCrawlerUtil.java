// src/main/java/com/smu/capstone/utils/EcampusCrawlerUtil.java
package com.smu.capstone.utils;

import com.smu.capstone.dto.AssignmentDTO;
import com.smu.capstone.dto.CourseDTO;
import org.apache.hc.client5.http.classic.methods.*;
import org.apache.hc.client5.http.impl.classic.*;
import org.apache.hc.core5.http.*;
import org.apache.hc.client5.http.entity.UrlEncodedFormEntity;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.apache.hc.core5.http.message.BasicNameValuePair;
import org.apache.hc.client5.http.protocol.HttpClientContext;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.*;

public class EcampusCrawlerUtil {

    private static final String LOGIN_URL = "https://ecampus.smu.ac.kr/login/index.php";
    private static final String MAIN_URL = "https://ecampus.smu.ac.kr/index.php";
    private static final String ASSIGN_URL_TEMPLATE = "https://ecampus.smu.ac.kr/mod/assign/index.php?id=%s";

    // ✅ Service에서 바로 사용할 수 있는 구조화 수집 메서드
    public static List<CourseDTO> collect(String username, String password) throws Exception {
        List<CourseDTO> courses = new ArrayList<>();

        try (CloseableHttpClient httpClient = HttpClients.createDefault()) {
            HttpClientContext context = HttpClientContext.create();

            // 1) 로그인
            HttpPost loginPost = new HttpPost(LOGIN_URL);
            List<NameValuePair> params = Arrays.asList(
                    new BasicNameValuePair("username", username),
                    new BasicNameValuePair("password", password)
            );
            loginPost.setEntity(new UrlEncodedFormEntity(params));
            try (ClassicHttpResponse loginResponse = httpClient.execute(loginPost, context)) {
                EntityUtils.consume(loginResponse.getEntity());
            }

            // 2) 메인 페이지
            HttpGet getMain = new HttpGet(MAIN_URL);
            try (ClassicHttpResponse response = httpClient.execute(getMain, context)) {
                Document doc = Jsoup.parse(EntityUtils.toString(response.getEntity()));
                Elements courseBoxes = doc.select(".course_box");

                for (Element box : courseBoxes) {
                    Element linkTag = box.selectFirst("a.course_link");
                    Element titleTag = box.selectFirst("h3");
                    Element professorTag = box.selectFirst("p.prof");
                    if (linkTag == null || titleTag == null) continue;

                    String courseTitle = titleTag.text().trim();
                    String courseLink = linkTag.attr("href").trim();
                    String professor = professorTag != null ? professorTag.text().trim() : "";

                    CourseDTO course = new CourseDTO(courseTitle, professor, courseLink);

                    // 3) 과제 테이블 파싱
                    Matcher matcher = Pattern.compile("id=(\\d+)").matcher(courseLink);
                    if (matcher.find()) {
                        String courseId = matcher.group(1);
                        String assignUrl = String.format(ASSIGN_URL_TEMPLATE, courseId);
                        HttpGet getAssign = new HttpGet(assignUrl);

                        try (ClassicHttpResponse assignResp = httpClient.execute(getAssign, context)) {
                            Document assignDoc = Jsoup.parse(EntityUtils.toString(assignResp.getEntity()));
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

    // ✅ 기존 파일 저장 기능 (원본 코드 유지)
    public static void runCrawler(String username, String password) throws Exception {
        try (CloseableHttpClient httpClient = HttpClients.createDefault()) {
            HttpClientContext context = HttpClientContext.create();
            HttpPost loginPost = new HttpPost(LOGIN_URL);
            List<NameValuePair> params = Arrays.asList(
                    new BasicNameValuePair("username", username),
                    new BasicNameValuePair("password", password)
            );
            loginPost.setEntity(new UrlEncodedFormEntity(params));
            try (ClassicHttpResponse loginResponse = httpClient.execute(loginPost, context)) {
                EntityUtils.consume(loginResponse.getEntity());
            }

            HttpGet getMain = new HttpGet(MAIN_URL);
            try (ClassicHttpResponse response = httpClient.execute(getMain, context)) {
                Document doc = Jsoup.parse(EntityUtils.toString(response.getEntity()));
                Elements courseBoxes = doc.select(".course_box");

                List<String> results = new ArrayList<>();

                for (Element box : courseBoxes) {
                    Element linkTag = box.selectFirst("a.course_link");
                    Element titleTag = box.selectFirst("h3");
                    Element professorTag = box.selectFirst("p.prof");

                    if (linkTag == null || titleTag == null) continue;

                    String courseTitle = titleTag.text().trim();
                    String courseLink = linkTag.attr("href").trim();
                    String professor = professorTag != null ? professorTag.text().trim() : "";

                    results.add(String.format("[과목명] %s\n[교수명] %s\n[링크] %s\n", courseTitle, professor, courseLink));

                    Matcher matcher = Pattern.compile("id=(\\d+)").matcher(courseLink);
                    if (matcher.find()) {
                        String courseId = matcher.group(1);
                        String assignUrl = String.format(ASSIGN_URL_TEMPLATE, courseId);
                        HttpGet getAssign = new HttpGet(assignUrl);

                        try (ClassicHttpResponse assignResp = httpClient.execute(getAssign, context)) {
                            Document assignDoc = Jsoup.parse(EntityUtils.toString(assignResp.getEntity()));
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
                    for (String line : results) {
                        writer.write(line + "\n");
                    }
                }

                System.out.println("✅ 모든 결과가 'assignments_result.txt' 파일에 저장되었습니다!");
            }
        }
    }
}
