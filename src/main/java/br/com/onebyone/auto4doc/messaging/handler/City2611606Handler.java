package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City2611606Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City3151800Dictionary;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
import br.com.onebyone.auto4doc.util.DateValidatorUsingDateTimeFormatter;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.normalizeString;

@Slf4j
public class City2611606Handler implements CityHandler {
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        nfse.setCancelada("N");
        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2611606Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2611606Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City2611606Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2611606Dictionary.NUMERO_NOTA)) {
                double d = convertValueToDouble(content.get(i + 1));
                if (d > 0) {
                    nfse.setNumeroNota(content.get(i + 1));
                    indexVisited.add(i + 1);
                } else {
                    nfse.setNumeroNota(content.get(i + 2));
                    indexVisited.add(i + 2);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2611606Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2611606Dictionary.DATA_HORA_EMISSAO)) {
                int numberOfLines = i + 3;
                DateValidatorUsingDateTimeFormatter dateValidator = new DateValidatorUsingDateTimeFormatter(dateFormat);
                for (int line = i + 1; line <= numberOfLines; line++) {
                    if (dateValidator.isValid(content.get(line))) {
                        nfse.setDhEmissao(LocalDateTime.parse(content.get(line), dateFormat));
                        indexVisited.add(line);
                        break;
                    }
                    indexVisited.add(line);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2611606Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2611606Dictionary.CODIGO_VERIFICACAO)) {
                if (TextSimilarityComparator.findSimilarity(City2611606Dictionary.NOTA_FISCAL_SERVICOS, normalizeString(content.get(i + 1))) > THRESHOLD_COMPARISON) {
                    nfse.setCodigoVerificacao(content.get(i + 2));
                    indexVisited.add(i + 2);
                } else {
                    nfse.setCodigoVerificacao(content.get(i + 3));
                    indexVisited.add(i + 3);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2611606Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2611606Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City2611606Dictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    String lineContent = normalizeString(content.get(line));

                    if (!cnpjExtracted) {
                        String cnpj = getCnpj(content.get(line));
                        if (cnpj != null){
                            cnpj = cnpj.replaceAll("[^0-9]", "");
                            prestador.setId(cnpj);
                            nfse.setPrestador(cnpj);

                            cnpjExtracted = true;
                        }
                    }

                    if (lineContent.startsWith(City2611606Dictionary.RAZAO_SOCIAL)) {
                        prestador.setNome(content.get(line).split(":")[1].replaceAll("^\\s+", ""));
                    }

                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2611606Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2611606Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City2611606Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON || line >= content.size()) {
                    String lineContent = normalizeString(content.get(line));
                    if (lineContent.startsWith(City2611606Dictionary.RAZAO_SOCIAL)) {
                        estabelecimento.setNome(content.get(line).split(":")[1].replaceAll("^\\s+", ""));
                    }

                    if (!cnpjExtracted) {
                        String cnpj = getCnpj(content.get(line));
                        if (cnpj != null){
                            cnpj = cnpj.replaceAll("[^0-9]", "");
                            estabelecimento.setId(cnpj);
                            nfse.setEstabelecimento(cnpj);

                            cnpjExtracted = true;
                        }
                    }

                    indexVisited.add(line);
                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City2611606Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City2611606Dictionary.DISCRIMINACAO_SERVICOS)) {
                indexVisited.add(i);

                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).startsWith(City2611606Dictionary.VALOR_SERVICO))) {
                    // Get ordem compra
                    OrdemCompra ordemCompra = getOrdemCompra(content.get(line));
                    if (ordemCompra != null){
                        nfse.setOrdemServico(ordemCompra.getNumero());
                        nfse.setOrdemServicoLinha(ordemCompra.getLinha());
                    }

                    discriminacao.append(content.get(line));
                    discriminacao.append("\n");
                    indexVisited.add(line);
                    line++;
                }
                nfse.setDescricao(discriminacao.toString());
                continue;
            }

            if (normalizedContent.startsWith(City2611606Dictionary.VALOR_SERVICO)) {
                double valor = convertValueToDouble(normalizedContent.split("=")[1]);
                nfse.setValorServico(valor);
                nfse.setValorNota(valor);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2611606Dictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2611606Dictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2611606Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2611606Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
            }

            if (TextSimilarityComparator.findSimilarity(City2611606Dictionary.DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2611606Dictionary.DEDUCOES)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
            }

            if (TextSimilarityComparator.findSimilarity(City2611606Dictionary.SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2611606Dictionary.SERVICO)) {
                String codigoServico = getCodigoServico(content.get(i + 1));
                String codigoServicoLC116 = getCodigoServico(content.get(i + 2));
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                }

                if (codigoServicoLC116 != null){
                    nfse.setServicoLC116(codigoServicoLC116);
                } else {
                    codigoServicoLC116 = getCodigoServico(content.get(i + 3));
                    nfse.setServicoLC116(codigoServicoLC116);
                }
            }
        }
        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.RECIFE.getCityCode(),
                        AvailableCities.RECIFE.getName(),
                        AvailableCities.RECIFE.getUf(),
                        null));
    }
}
