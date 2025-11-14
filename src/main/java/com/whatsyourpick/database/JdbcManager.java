package com.whatsyourpick.database;

import com.whatsyourpick.model.Category;
import com.whatsyourpick.model.Contestant;

import java.sql.*;
import java.util.*;

public class JdbcManager implements DatabaseManager {

    private Connection conn;

    private static final Map<String, String> categoryImagePaths = new HashMap<>();

    static {
        categoryImagePaths.put("여자아이돌", "images/categories/female-idol.jpg");
        categoryImagePaths.put("남자아이돌", "images/categories/male-idol.jpg");
        categoryImagePaths.put("음식", "images/categories/food.jpg");
        categoryImagePaths.put("여행지", "images/categories/travel.jpg");
        categoryImagePaths.put("남자배우", "images/categories/male-actor.jpg");
        categoryImagePaths.put("여자배우", "images/categories/female-actor.jpg");
        categoryImagePaths.put("드라마", "images/categories/movie-drama.jpg");
        categoryImagePaths.put("애니메이션", "images/categories/animation.jpg");
    }

    @Override
    public void initialize() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");

            String url = "jdbc:mysql://localhost:3306/idealcup?useSSL=false&serverTimezone=Asia/Seoul";
            String user = "root";
            String password = "1120";

            conn = DriverManager.getConnection(url, user, password);
            System.out.println("✅ 데이터베이스 연결 성공!");

        } catch (ClassNotFoundException e) {
            System.err.println("❌ JDBC 드라이버 오류: " + e.getMessage());
        } catch (SQLException e) {
            System.err.println("❌ 데이터베이스 연결 실패: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------
    //  카테고리 목록 (contestant.category ENUM에서 distinct로 가져오기)
    // ------------------------------------------------------------
    @Override
    public List<Category> getAllCategories() {
        List<Category> categories = new ArrayList<>();

        String sql =
                "SELECT category, COUNT(*) AS count " +
                        "FROM contestant " +
                        "GROUP BY category";

        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            long id = 1;

            while (rs.next()) {
                String name = rs.getString("category");
                int count = rs.getInt("count");

                String imagePath = categoryImagePaths.getOrDefault(name, "images/categories/default.jpg");

                Category category = new Category(id++, name, imagePath);
                category.setContestantCount(count);

                categories.add(category);
                System.out.println("📂 카테고리 로드: " + name + " (" + count + "개)");
            }

        } catch (SQLException e) {
            System.err.println("❌ 카테고리 조회 오류: " + e.getMessage());
        }

        return categories;
    }

    // ------------------------------------------------------------
    //  특정 카테고리의 contestant 조회
    // ------------------------------------------------------------
    @Override
    public List<Contestant> getContestantsByCategory(String categoryName) {
        List<Contestant> list = new ArrayList<>();

        String sql =
                "SELECT id, name, image_path " +
                        "FROM contestant " +
                        "WHERE category = ?";

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, categoryName);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    long id = rs.getLong("id");
                    String name = rs.getString("name");
                    String imagePath = rs.getString("image_path");

                    list.add(new Contestant(id, name, imagePath, null));
                }
            }

            System.out.println("👤 " + categoryName + " 후보자 " + list.size() + "명 로드");

        } catch (SQLException e) {
            System.err.println("❌ 후보자 조회 오류: " + e.getMessage());
        }

        return list;
    }

    // ------------------------------------------------------------
    //  단일 카테고리 정보 조회
    // ------------------------------------------------------------
    @Override
    public Category getCategoryByName(String categoryName) {

        String sql =
                "SELECT COUNT(*) AS count " +
                        "FROM contestant " +
                        "WHERE category = ?";

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, categoryName);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    int count = rs.getInt("count");

                    String imagePath = categoryImagePaths.getOrDefault(categoryName, "images/categories/default.jpg");

                    Category category = new Category(null, categoryName, imagePath);
                    category.setContestantCount(count);

                    return category;
                }
            }

        } catch (SQLException e) {
            System.err.println("❌ 단일 카테고리 조회 오류: " + e.getMessage());
        }

        return null;
    }

    @Override
    public void close() {
        try {
            if (conn != null && !conn.isClosed()) {
                conn.close();
                System.out.println("✅ 데이터베이스 연결 종료");
            }
        } catch (SQLException e) {
            System.err.println("❌ DB 종료 오류: " + e.getMessage());
        }
    }
}