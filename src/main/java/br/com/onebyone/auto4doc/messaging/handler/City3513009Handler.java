package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3507506Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City3513009Dictionary;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.normalizeString;

@Slf4j
public class City3513009Handler implements CityHandler{
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        Locale brazilLocale = new Locale("pt", "BR");
        DateTimeFormatter dateTimeFormat = new DateTimeFormatterBuilder()
                .parseCaseInsensitive()
                .appendPattern("dd/MMM/yyyy HH:mm:ss")
                .toFormatter(brazilLocale);
        DateTimeFormatter dateFormat = new DateTimeFormatterBuilder()
                .parseCaseInsensitive()
                .appendPattern("dd/MMM/yyyy")
                .toFormatter(brazilLocale);

        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        nfse.setIssRetido("S");
        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3513009Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513009Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (normalizedContent.contains(City3513009Dictionary.NUMERO_NOTA)) {
                String[] strings = normalizedContent.split(":");
                nfse.setNumeroNota(strings[1].replaceAll("\\s+",""));
                nfse.setCancelada("N");
                continue;
            }

            if (normalizedContent.startsWith(City3513009Dictionary.NUMERO_NOTA_2)) {
                String[] strings = normalizedContent.split(":");
                nfse.setNumeroNota(strings[1].replaceAll("\\s+",""));
                nfse.setCancelada("N");
                continue;
            }

            if (normalizedContent.contains(City3513009Dictionary.RPS)) {
                String[] strings = normalizedContent.split(":");
                if (strings.length > 1) nfse.setRpsNumero(strings[1].replaceAll("\\s+",""));
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3513009Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513009Dictionary.DATA_HORA_EMISSAO)) {
                try {
                    if (content.get(i + 4).contains(":")) {
                        String dateTime = content.get(i + 2) + " " + content.get(i + 4);
                        nfse.setDhEmissao(LocalDateTime.parse(dateTime, dateTimeFormat));
                        indexVisited.add(i + 2);
                        indexVisited.add(i + 4);
                    } else {
                        String date = content.get(i + 2);
                        nfse.setDhEmissao(LocalDate.parse(date, dateFormat).atStartOfDay());
                        indexVisited.add(i + 2);
                    }
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3513009Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513009Dictionary.CODIGO_VERIFICACAO)) {
                int index = i + 1;
                while (index < content.size()) {
                    if (content.get(index).matches("\\S*")) {
                        nfse.setCodigoVerificacao(content.get(index));
                        indexVisited.add(index);
                        break;
                    }
                    index++;
                }
                continue;
            }


            if (TextSimilarityComparator.findSimilarity(City3513009Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513009Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3513009Dictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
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

                    if (lineContent.contains(City3513009Dictionary.RAZAO_SOCIAL)) {
                        String[] strings = content.get(line).split(":");
                        prestador.setNome(strings[1].replaceAll("^\\s+", ""));
                    }

                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3513009Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513009Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3513009Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    String lineContent = normalizeString(content.get(line));

                    if (lineContent.contains(City3513009Dictionary.RAZAO_SOCIAL)) {
                        String[] strings = content.get(line).split(":");
                        estabelecimento.setNome(strings[1].replaceAll("^\\s+", ""));
                    }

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

                    indexVisited.add(line);

                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City3513009Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3513009Dictionary.DISCRIMINACAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(TextSimilarityComparator.findSimilarity(City3513009Dictionary.INFORMACOES_COMPLEMENTARES, normalizeString(content.get(line))) > THRESHOLD_COMPARISON)) {
                    // Get ordem compra
                    OrdemCompra ordemCompra = getOrdemCompra(content.get(line));
                    if (ordemCompra != null){
                        nfse.setOrdemServico(ordemCompra.getNumero());
                        nfse.setOrdemServicoLinha(ordemCompra.getLinha());
                    }

                    discriminacao.append(content.get(line)).append("\n");
                    indexVisited.add(line);
                    line++;
                }
                nfse.setDescricao(discriminacao.toString());
                continue;
            }

            if (normalizedContent.contains(City3513009Dictionary.VALOR_TOTAL_NOTA)) {
                String[] strings = normalizedContent.split(" = ");
                nfse.setValorServico(convertValueToDouble(strings[1]));
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3513009Dictionary.VALOR_LIQUIDO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513009Dictionary.VALOR_LIQUIDO_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3513009Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513009Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
            }

            if (TextSimilarityComparator.findSimilarity(City3513009Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513009Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
            }

            if (TextSimilarityComparator.findSimilarity(City3513009Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513009Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
            }

            if (TextSimilarityComparator.findSimilarity(City3513009Dictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513009Dictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
            }

            if (TextSimilarityComparator.findSimilarity(City3513009Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513009Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
            }

            if (TextSimilarityComparator.findSimilarity(City3513009Dictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513009Dictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3513009Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513009Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (normalizedContent.contains(City3513009Dictionary.ISS_RETIDO)) {
                if (normalizedContent.contains("prestador")) {
                    nfse.setIssRetido("N");
                } else {
                    nfse.setIssRetido("S");
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3513009Dictionary.SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3513009Dictionary.SERVICO)) {
                String[] codigoServico = content.get(i + 1).split("Serviço:");
                String Servico = codigoServico[1].replaceAll("[^0-9]", "");
                nfse.setServico(getCodigoServico(Servico));
                nfse.setServicoLC116(getCodigoServico(Servico));
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.COTIA.getCityCode(),
                        AvailableCities.COTIA.getName(),
                        AvailableCities.COTIA.getUf(),
                        null));
    }
}
