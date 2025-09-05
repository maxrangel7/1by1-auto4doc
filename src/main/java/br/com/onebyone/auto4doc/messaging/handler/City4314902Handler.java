package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3539202Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City4314902Dictionary;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.normalizeString;

@Slf4j
public class City4314902Handler implements CityHandler{
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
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

            if (normalizedContent.contains(City4314902Dictionary.NOTA_FISCAL_SERVICOS) && labelVisited.add(City4314902Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City4314902Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4314902Dictionary.DATA_HORA_EMISSAO)) {
                try {
                    String dataHoraString = content.get(i + 4);
                    if (dataHoraString.contains("às")) {
                        String dataHora = dataHoraString.replace("às", "");
                        dataHora = dataHora.replaceAll("\\s+", " ");
                        nfse.setDhEmissao(LocalDateTime.parse(dataHora, dateFormat));
                        indexVisited.add(i + 4);
                    } else {
                        String data = content.get(i + 4);
                        String[] hora = content.get(i + 5).split("às");
                        if (hora.length > 0) {
                            String dataHora = data + " " + hora[1];
                            dataHora = dataHora.replaceAll("\\s+", " ");
                            nfse.setDhEmissao(LocalDateTime.parse(dataHora, dateFormat));
                            indexVisited.add(i + 4);
                            indexVisited.add(i + 5);
                        } else {
                            String hora2 = content.get(i + 6);
                            String dataHora = data + " " + hora2;
                            dataHora = dataHora.replaceAll("\\s+", " ");
                            nfse.setDhEmissao(LocalDateTime.parse(dataHora, dateFormat));
                            indexVisited.add(i + 4);
                            indexVisited.add(i + 5);
                        }
                    }
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (normalizedContent.startsWith(City4314902Dictionary.NUMERO_NOTA) && labelVisited.add(City4314902Dictionary.NUMERO_NOTA)) {
                Pattern patternNumero = Pattern.compile("([0-9]{4}[\\\\/][0-9]{1,4})");
                Matcher matcher = patternNumero.matcher(normalizedContent);
                if (matcher.find()) {
                    nfse.setNumeroNota(matcher.group(1));
                    nfse.setCancelada("N");
                }
                continue;
            }

            if (normalizedContent.startsWith(City4314902Dictionary.NUMERO_NOTA_2) && labelVisited.add(City4314902Dictionary.NUMERO_NOTA_2)) {
                Pattern patternNumero = Pattern.compile("([0-9]{4}[\\\\/][0-9]{1,4})");
                Matcher matcher = patternNumero.matcher(normalizedContent);
                if (matcher.find()) {
                    nfse.setNumeroNota(matcher.group(1));
                    nfse.setCancelada("N");
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4314902Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4314902Dictionary.CODIGO_VERIFICACAO)) {
                if (content.get(i + 3).matches("^(?=.*[A-Za-z])(?=.*\\d).+$")) {
                    if (content.get(i + 3).contains("às")) {
                        if (content.get(i + 4).matches("^(?=.*[A-Za-z])(?=.*\\d).+$")) {
                            nfse.setCodigoVerificacao(content.get(i + 4));
                        } else {
                            nfse.setCodigoVerificacao(content.get(i + 5));
                        }
                    } else {
                        nfse.setCodigoVerificacao(content.get(i + 3));
                    }
                } else if (content.get(i + 4).matches("^(?=.*[A-Za-z])(?=.*\\d).+$")) {
                    nfse.setCodigoVerificacao(content.get(i + 4));
                } else if (content.get(i + 5).matches("^(?=.*[A-Za-z])(?=.*\\d).+$")) {
                    nfse.setCodigoVerificacao(content.get(i + 5));
                } else {
                    nfse.setCodigoVerificacao(content.get(i + 6));
                }

                boolean cnpjExtracted = false;
                int line = i + 1;
                while (!(TextSimilarityComparator.findSimilarity(City4314902Dictionary.TOMADOR_SERVICOS, normalizeString(content.get(line))) > THRESHOLD_COMPARISON)) {
                    String lineContent = normalizeString(content.get(line));

                    if (lineContent.startsWith(City4314902Dictionary.CPF_CNPJ)) {
                        String[] razaoSocial = content.get(line - 1).split(" ");
                        if (razaoSocial.length > 1) {
                            prestador.setNome(content.get(line - 1));
                        } else {
                            prestador.setNome(content.get(line - 2));
                        }
                    }

                    if (!cnpjExtracted) {
                        String cnpj = getCnpj(content.get(line));
                        if (cnpj != null) {
                            cnpj = cnpj.replaceAll("[^0-9]", "");
                            prestador.setId(cnpj);
                            nfse.setPrestador(cnpj);

                            cnpjExtracted = true;
                            indexVisited.add(line);
                            continue;
                        }
                    }
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                    line++;
                }
            }

            if (TextSimilarityComparator.findSimilarity(City4314902Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4314902Dictionary.TOMADOR_SERVICOS)) {
                estabelecimento.setNome(content.get(i + 3));
                indexVisited.add(i + 3);
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City4314902Dictionary.DISCRIMINACAO_SERVICOS, normalizeString(content.get(line))) < THRESHOLD_COMPARISON) {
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

            if ((TextSimilarityComparator.findSimilarity(City4314902Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City4314902Dictionary.DISCRIMINACAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).contains(City4314902Dictionary.SERVICO))) {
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

            if (TextSimilarityComparator.findSimilarity(City4314902Dictionary.SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4314902Dictionary.SERVICO)) {
                String codigoServico = getCodigoServico(content.get(i + 1));
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                }
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4314902Dictionary.CODIGO_SERVICO_LC_116, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4314902Dictionary.CODIGO_SERVICO_LC_116)) {
                String codigoServico = getCodigoServico(content.get(i + 1));
                if (codigoServico != null){
                    nfse.setServicoLC116(codigoServico);
                }
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4314902Dictionary.VALOR_SERVICO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4314902Dictionary.VALOR_SERVICO_NOTA)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4314902Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4314902Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4314902Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4314902Dictionary.ISS_RETIDO)) {
                if (TextSimilarityComparator.findSimilarity(City4314902Dictionary.ALIQUOTA_ISSQN, normalizeString(content.get(i + 1))) > THRESHOLD_COMPARISON) {
                    nfse.setIssRetido("N");
                    continue;
                }
                if (convertValueToDouble(content.get(i + 1)) > 0) {
                    nfse.setIssRetido("S");
                } else {
                    nfse.setIssRetido("N");
                }
                indexVisited.add(i + 1);
            }

            if (TextSimilarityComparator.findSimilarity(City4314902Dictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4314902Dictionary.ALIQUOTA_ISSQN)) {
                if (TextSimilarityComparator.findSimilarity(City4314902Dictionary.VALOR_LIQUIDO_NOTA, normalizeString(content.get(i + 1))) > THRESHOLD_COMPARISON) continue;
                if (content.get(i + 1).contains("%")) {
                    nfse.setAliqIss(convertValueToDouble(content.get(i + 1),0));
                    indexVisited.add(i + 1);
                    continue;
                } else continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4314902Dictionary.VALOR_LIQUIDO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4314902Dictionary.VALOR_LIQUIDO_NOTA)) {
                if (TextSimilarityComparator.findSimilarity(City4314902Dictionary.ALIQUOTA_ISSQN, normalizeString(content.get(i + 1))) > THRESHOLD_COMPARISON) {
                    if (content.get(i + 2).contains("%")) {
                        nfse.setValorNota(convertValueToDouble(content.get(i + 3)));
                        indexVisited.add(i + 3);
                        continue;
                    } else {
                        nfse.setValorNota(convertValueToDouble(content.get(i + 2)));
                        indexVisited.add(i + 2);
                        continue;
                    }
                }
                nfse.setValorNota(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4314902Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4314902Dictionary.VALOR_ISS)) {
                if (TextSimilarityComparator.findSimilarity(City4314902Dictionary.OUTRAS_INFORMACOES, normalizeString(content.get(i + 1))) > THRESHOLD_COMPARISON) continue;
                nfse.setValorIss(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.PORTO_ALEGRE.getCityCode(),
                        AvailableCities.PORTO_ALEGRE.getName(),
                        AvailableCities.PORTO_ALEGRE.getUf(),
                        null));
    }
}
