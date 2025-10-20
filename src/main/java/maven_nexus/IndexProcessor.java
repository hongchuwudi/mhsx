package maven_nexus;

import java.io.*;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.sql.*;
import java.util.*;

public class IndexProcessor {
    public void processToDatabase(File indexFile) throws Exception {
        int batchSize = 1000;
        Set<String> seenCoordinates = new HashSet<>(); // 用于去重
        List<Artifact> batch = new ArrayList<>(batchSize);

        String sql = "INSERT INTO maven_artifacts " +
                "(partition_key, group_id, artifact_id, version, full_name, group_hash, artifact_hash) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            conn.setAutoCommit(false);

            int totalCount = 0;
            int duplicateCount = 0;

            try (InputStream is = Files.newInputStream(indexFile.toPath());
                 BufferedInputStream bis = new BufferedInputStream(is)) {

                byte[] buffer = new byte[8192];
                int bytesRead;

                while ((bytesRead = bis.read(buffer)) != -1) {
                    List<Artifact> artifacts = parseBuffer(buffer, bytesRead);
                    for (Artifact artifact : artifacts) {
                        // 检查是否重复
                        String coordinateKey = artifact.getGroupId() + ":" + artifact.getArtifactId() + ":" + artifact.getVersion();
                        if (!seenCoordinates.contains(coordinateKey)) {
                            seenCoordinates.add(coordinateKey);
                            addToBatch(pstmt, artifact);
                            batch.add(artifact);
                            totalCount++;

                            if (batch.size() >= batchSize) {
                                executeBatch(pstmt, conn, batch, totalCount, duplicateCount);
                            }
                        } else {
                            duplicateCount++;
                        }
                    }
                }

                // 处理剩余记录
                if (!batch.isEmpty()) {
                    executeBatch(pstmt, conn, batch, totalCount, duplicateCount);
                }

                conn.commit();
                System.out.println("处理完成! 有效记录: " + totalCount + " 条, 重复记录: " + duplicateCount + " 条");
            }
        }
    }

    // 修改批量执行方法，添加重复计数
    private void executeBatch(PreparedStatement pstmt, Connection conn,
                              List<Artifact> batch, int totalCount, int duplicateCount) throws SQLException {
        try {
            pstmt.executeBatch();
            conn.commit();
            batch.clear();
            System.out.println("已提交批次，累计有效: " + totalCount + " 条, 重复: " + duplicateCount + " 条");
        } catch (BatchUpdateException e) {
            // 如果批量插入失败，改为逐条插入
            System.out.println("批量插入失败，改为逐条插入...");
            conn.rollback();
            insertOneByOne(pstmt, conn, batch, totalCount, duplicateCount);
        }
    }

    // 逐条插入处理重复
    private void insertOneByOne(PreparedStatement pstmt, Connection conn,
                                List<Artifact> batch, int totalCount, int duplicateCount) throws SQLException {
        int successCount = 0;
        int failCount = 0;

        for (Artifact artifact : batch) {
            try {
                addToBatch(pstmt, artifact);
                pstmt.executeUpdate();
                successCount++;
            } catch (SQLIntegrityConstraintViolationException e) {
                // 忽略重复记录
                duplicateCount++;
                failCount++;
            }
        }

        conn.commit();
        batch.clear();
        System.out.println("逐条插入完成 - 成功: " + successCount + " 条, 重复: " + failCount + " 条");
        System.out.println("累计有效: " + (totalCount - batch.size() + successCount) + " 条, 总重复: " + duplicateCount + " 条");
    }

    // 解析缓冲区中的记录
    private List<Artifact> parseBuffer(byte[] buffer, int bytesRead) {
        List<Artifact> artifacts = new ArrayList<>();

        for (int i = 0; i < bytesRead - 20; i++) {
            if (isCompleteRecordStart(buffer, i)) {
                String record = extractCompleteRecord(buffer, i, 200);
                Artifact artifact = parseArtifact(record);
                if (artifact != null) {
                    artifacts.add(artifact);
                }
            }
        }

        return artifacts;
    }

    // 检查是否是完整记录的开始
    private boolean isCompleteRecordStart(byte[] buffer, int start) {
        int firstPipe = findNextPipe(buffer, start);
        if (firstPipe == -1) return false;

        int secondPipe = findNextPipe(buffer, firstPipe + 1);
        if (secondPipe == -1) return false;

        int thirdPipe = findNextPipe(buffer, secondPipe + 1);
        if (thirdPipe == -1) return false;

        String groupId = extractField(buffer, start, firstPipe);
        String artifactId = extractField(buffer, firstPipe + 1, secondPipe);
        String version = extractField(buffer, secondPipe + 1, thirdPipe);

        return isValidGroupId(groupId) &&
                isValidArtifactId(artifactId) &&
                isValidVersion(version);
    }

    // 解析单条记录为Artifact对象
    private Artifact parseArtifact(String record) {
        String[] parts = record.split("\\|");
        if (parts.length >= 3) {
            Artifact artifact = new Artifact();
            artifact.setGroupId(cleanField(parts[0]));
            artifact.setArtifactId(cleanField(parts[1]));
            artifact.setVersion(cleanField(parts[2]));
            artifact.setFullName(artifact.getGroupId() + ":" + artifact.getArtifactId() + ":" + artifact.getVersion());

            // 计算分区和哈希
            artifact.setPartitionKey((byte) (Math.abs(artifact.getGroupId().hashCode()) % 16));
            artifact.setGroupHash(calculateMD5(artifact.getGroupId()));
            artifact.setArtifactHash(calculateMD5(artifact.getArtifactId()));

            return artifact;
        }
        return null;
    }

    // 工具方法
    private int findNextPipe(byte[] buffer, int start) {
        for (int i = start; i < buffer.length; i++) {
            if (buffer[i] == '|') return i;
            if (buffer[i] == 0) return -1;
        }
        return -1;
    }

    // 提取字段
    private String extractField(byte[] buffer, int start, int end) {
        StringBuilder sb = new StringBuilder();
        for (int i = start; i < end && i < buffer.length; i++) {
            byte b = buffer[i];
            if (b == 0) break;
            sb.append((char) b);
        }
        return sb.toString();
    }

    // 提取完整的记录
    private String extractCompleteRecord(byte[] buffer, int start, int maxLength) {
        StringBuilder sb = new StringBuilder();
        for (int i = start; i < buffer.length && i < start + maxLength; i++) {
            byte b = buffer[i];
            if (b == 0) break;
            sb.append((char) b);
        }
        return sb.toString();
    }

    // 清理字段
    private String cleanField(String field) {
        return field.trim().replaceAll("[^\\x20-\\x7E]", "");
    }

    // 验证GroupId
    private boolean isValidGroupId(String str) {
        return str.length() >= 2 &&
                !str.matches(".*\\d{10,}.*") &&
                !str.matches("^\\d+$") &&
                str.matches("^[a-zA-Z].*");
    }

    // 验证ArtifactId
    private boolean isValidArtifactId(String str) {
        return str.length() >= 2 &&
                !str.matches(".*\\d{10,}.*") &&
                !str.matches("^\\d+$");
    }

    // 验证版本号
    private boolean isValidVersion(String str) {
        return str.length() >= 1 &&
                (str.contains(".") || str.matches(".*[a-zA-Z].*"));
    }

    // 计算MD5
    private byte[] calculateMD5(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            return md.digest(input.getBytes());
        } catch (Exception e) {
            return new byte[16];
        }
    }

    // 添加记录到批量处理
    private void addToBatch(PreparedStatement pstmt, Artifact artifact) throws SQLException {
        pstmt.setByte(1, artifact.getPartitionKey());
        pstmt.setString(2, artifact.getGroupId());
        pstmt.setString(3, artifact.getArtifactId());
        pstmt.setString(4, artifact.getVersion());
        pstmt.setString(5, artifact.getFullName());
        pstmt.setBytes(6, artifact.getGroupHash());
        pstmt.setBytes(7, artifact.getArtifactHash());
        pstmt.addBatch();
    }

    // 批量处理
    private void executeBatch(PreparedStatement pstmt, Connection conn, List<Artifact> batch, int totalCount) throws SQLException {
        pstmt.executeBatch();
        conn.commit();
        batch.clear();
        System.out.println("已提交批次，累计: " + totalCount + " 条记录");
    }
}