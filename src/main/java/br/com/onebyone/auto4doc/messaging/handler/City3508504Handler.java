package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3507506Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City3508504Dictionary;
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
public class City3508504Handler implements CityHandler{
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        int linhaDeducoes = 5;
        int linhaAliquotaIss  = 5;
        int linhaValorIss  = 5;
        int linhaIssRetido  = 5;

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3508504Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3508504Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City3508504Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3508504Dictionary.NUMERO_NOTA)) {
                String[] strings = content.get(i + 1).split("/");
                nfse.setNumeroNota(strings[0].replaceAll("[^0-9]", ""));
                nfse.setSerie(strings[1]);
                nfse.setCancelada("N");
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3508504Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3508504Dictionary.DATA_HORA_EMISSAO)) {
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

            if (TextSimilarityComparator.findSimilarity(City3508504Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3508504Dictionary.CODIGO_VERIFICACAO)) {
                int index = i + 3;
                while (index < content.size()) {
                    if (content.get(index).matches("\\S*")) {
                        nfse.setCodigoVerificacao(content.get(index));
                        indexVisited.add(index);
                        break;
                    }
                    index++;
                }
            }

            if (normalizedContent.startsWith(City3508504Dictionary.RPS)) {
                String[] strings = content.get(i).split(" ");
                nfse.setRpsNumero(strings[2].replaceAll("\\s", ""));
                nfse.setRpsSerie(strings[4].replaceAll("[^A-Za-z0-9]",""));
            }

            if (normalizedContent.startsWith(City3508504Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3508504Dictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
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

                    if (lineContent.startsWith(City3508504Dictionary.RAZAO_SOCIAL)) {
                        if (lineContent.contains(":")) {
                            String[] strings = content.get(line).split("Social:");
                            prestador.setNome(strings[1]);
                            indexVisited.add(line);
                        } else {
                            String[] strings = content.get(line).split("Social");
                            prestador.setNome(strings[1]);
                            indexVisited.add(line);
                        }
                    }

                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3508504Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3508504Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3508504Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    String lineContent = normalizeString(content.get(line));

                    // Usa regexpara identificar o CNPJ
                    if (!cnpjExtracted) {
                        String cnpj = getCnpj(content.get(line));
                        if (cnpj != null){
                            cnpj = cnpj.replaceAll("[^0-9]", "");
                            estabelecimento.setId(cnpj);
                            nfse.setEstabelecimento(cnpj);

                            cnpjExtracted = true;
                        }
                    }

                    if (lineContent.startsWith(City3508504Dictionary.RAZAO_SOCIAL)) {
                        String[] strings = content.get(line).split(":");
                        String razaoSocial;
                        if (strings.length > 1) {
                            razaoSocial = strings[1];
                        } else {
                            razaoSocial = content.get(line).split("Social")[1];
                        }
                        estabelecimento.setNome(razaoSocial.stripLeading());
                        indexVisited.add(line);
                    }

                    indexVisited.add(line);

                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City3508504Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3508504Dictionary.DISCRIMINACAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).contains(City3508504Dictionary.OUTRAS_INFORMACOES))) {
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

            if (normalizedContent.startsWith(City3508504Dictionary.VALOR_TOTAL_NOTA)) {
                if (normalizedContent.contains("=")) {
                    String[] strings = normalizedContent.split("=");
                    double valor = convertValueToDouble(strings[1]);
                    nfse.setValorNota(valor);
                    nfse.setValorServico(valor);
                    continue;
                } else {
                    String[] strings = normalizedContent.split(":");
                    double valor = convertValueToDouble(strings[1]);
                    nfse.setValorNota(valor);
                    nfse.setValorServico(valor);
                    continue;
                }

            }

            if (normalizedContent.startsWith(City3508504Dictionary.CODIGO_SERVICO)) {
                String codigoServico = getCodigoServico(normalizedContent);
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                    nfse.setServicoLC116(codigoServico);
                }
            }

            if (TextSimilarityComparator.findSimilarity(City3508504Dictionary.DESCONTO_INCONDICIONAL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3508504Dictionary.DESCONTO_INCONDICIONAL)) {
                linhaDeducoes = 4;
                linhaAliquotaIss = 2;
                linhaValorIss = 2;
                linhaIssRetido = 4;
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3508504Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3508504Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + linhaDeducoes)));
                indexVisited.add(i + linhaDeducoes);
                continue;
            }

            if (normalizedContent.startsWith(City3508504Dictionary.ALIQUOTA_ISS)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + linhaAliquotaIss)));
                indexVisited.add(i + linhaAliquotaIss);
                continue;
            }

            if (normalizedContent.startsWith(City3508504Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + linhaValorIss)));
                indexVisited.add(i + linhaValorIss);
                continue;
            }

            if (normalizedContent.contains(City3508504Dictionary.ISS_RETIDO)) {
                if (convertValueToDouble(content.get(i + linhaIssRetido)) > 0) {
                    nfse.setIssRetido("S");
                } else {
                    nfse.setIssRetido("N");
                }
                indexVisited.add(i + linhaIssRetido);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3508504Dictionary.FORMA_PAGAMENTO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3508504Dictionary.FORMA_PAGAMENTO)) {
                nfse.setFormaPagamento(content.get(i + 1));
                indexVisited.add(i + 1);
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.CACAPAVA.getCityCode(),
                        AvailableCities.CACAPAVA.getName(),
                        AvailableCities.CACAPAVA.getUf(),
                        null));
    }
}
