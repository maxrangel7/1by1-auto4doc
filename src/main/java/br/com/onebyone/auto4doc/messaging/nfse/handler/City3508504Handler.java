package br.com.onebyone.auto4doc.messaging.nfse.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.nfse.dictionary.City3508504Dictionary;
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

import static br.com.onebyone.auto4doc.messaging.model.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.model.ConvertValues.normalizeString;

@Slf4j
public class City3508504Handler implements CityHandler{
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, AgenteEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;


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
                int numberOfLines = i + 3;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    if (content.get(line).matches("^(?=.*[A-Za-z])(?=.*\\d).+$")) {
                        nfse.setCodigoVerificacao(content.get(line));
                        indexVisited.add(line);
                        break;
                    }
                }
                continue;
            }

            if (normalizedContent.startsWith(City3508504Dictionary.RPS)) {
                String[] strings = content.get(i).split(" ");
                nfse.setRpsNumero(strings[2].replaceAll("\\s", ""));
                nfse.setRpsSerie(strings[4].replaceAll("[^A-Za-z0-9]",""));
                continue;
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

            if (normalizedContent.startsWith(City3508504Dictionary.PRESTADOR_SERVICOS_2)) {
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
                while (TextSimilarityComparator.findSimilarity(City3508504Dictionary.VALOR_CBS, normalizedContent) < THRESHOLD_COMPARISON) {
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

            if (TextSimilarityComparator.findSimilarity(City3508504Dictionary.TOMADOR_SERVICOS_2, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3508504Dictionary.TOMADOR_SERVICOS_2)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3508504Dictionary.VALOR_CBS, normalizedContent) < THRESHOLD_COMPARISON) {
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

            if (normalizedContent.startsWith(City3508504Dictionary.VALOR_CBS)) {
                double valorCbs = convertValueToDouble(content.get(i + 3).split(" ")[1]);
                nfse.setValorCbs(valorCbs);
                indexVisited.add(i + 3);
                continue;
            }

            if (normalizedContent.startsWith(City3508504Dictionary.VALOR_IBS)) {
                String[] valorIbs = content.get(i + 3).split(":");
                if (valorIbs.length > 1) {
                    nfse.setValorIbs(convertValueToDouble(valorIbs[1]));
                }
                indexVisited.add(i + 3);
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City3508504Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3508504Dictionary.DISCRIMINACAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).startsWith(City3508504Dictionary.VALOR_TOTAL_NOTA))) {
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
                    nfse.setValorServico(valor);
                    nfse.setValorNota(valor);
                    continue;
                } else {
                    String[] strings = normalizedContent.split(":");
                    double valor = convertValueToDouble(strings[1]);
                    nfse.setValorServico(valor);
                    nfse.setValorNota(valor);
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


            if (normalizedContent.startsWith(City3508504Dictionary.ALIQUOTA_ISS)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i - 3)));
                indexVisited.add(i - 3);

                if (content.get(i - 1).equals("NAO")) {
                    nfse.setIssRetido("N");
                } else if (content.get(i - 1).equals("SIM")) {
                    nfse.setIssRetido("S");
                }
                indexVisited.add(i - 1);

                nfse.setAliqIss(convertValueToDouble(content.get(i + 2)));
                indexVisited.add(i + 2);
                continue;
            }

            if (normalizedContent.startsWith(City3508504Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 2)));
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3508504Dictionary.TRIB, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3508504Dictionary.TRIB)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 1)));
                nfse.setValorCofins(convertValueToDouble(content.get(i + 2)));
                nfse.setValorCsll(convertValueToDouble(content.get(i + 3)));
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 4)));
                continue;
            }

            if (normalizedContent.startsWith(City3508504Dictionary.VALOR_LIQUIDO)) {
                if (normalizedContent.contains("=")) {
                    String[] strings = normalizedContent.split("=");
                    double valor = convertValueToDouble(strings[1]);
                    nfse.setValorNota(valor);
                } else {
                    String[] strings = normalizedContent.split(":");
                    double valor = convertValueToDouble(strings[1]);
                    nfse.setValorNota(valor);
                }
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
