package br.com.onebyone.auto4doc.db.entity;

import com.amazonaws.services.dynamodbv2.datamodeling.DynamoDBHashKey;
import com.amazonaws.services.dynamodbv2.datamodeling.DynamoDBTable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = false)
@DynamoDBTable(tableName = "auto4doc_upload")
public class UploadEntity {
    @EqualsAndHashCode.Include
    @DynamoDBHashKey(attributeName = "id")
    private Long id;
}
