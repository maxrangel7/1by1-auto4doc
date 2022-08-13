package br.com.onebyone.auto4doc.db.entity;

import com.amazonaws.services.dynamodbv2.datamodeling.DynamoDBAttribute;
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

    @DynamoDBAttribute
    private String nomeArquivo;

    @DynamoDBAttribute
    private String dataEnvio;

    @DynamoDBAttribute
    private String situacao;

    @DynamoDBAttribute
    private String razaoSocial;

    @DynamoDBAttribute
    private String numeroNota;

    @DynamoDBAttribute
    private String serieNota;

    @DynamoDBAttribute
    private String dataEmissao;

    @DynamoDBAttribute
    private String usuario;
}
