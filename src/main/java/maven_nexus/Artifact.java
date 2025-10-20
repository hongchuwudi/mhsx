package maven_nexus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

// 索引文件信息
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Artifact {
    private byte partitionKey;
    private String groupId;
    private String artifactId;
    private String version;
    private String sha1;
    private String md5;
    private String fullName;

    private byte[] groupHash;
    private byte[] artifactHash;
}