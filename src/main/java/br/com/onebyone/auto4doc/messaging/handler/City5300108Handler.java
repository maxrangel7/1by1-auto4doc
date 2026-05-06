package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3117900Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City3502804Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City5300108Dictionary;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
import br.com.onebyone.auto4doc.util.DateValidatorUsingDateTimeFormatter;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.normalizeString;

@Slf4j
public class City5300108Handler implements CityHandler {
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

            if (normalizedContent.startsWith(City5300108Dictionary.NOTA_FISCAL_SERVICOS) && labelVisited.add(City5300108Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City5300108Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5300108Dictionary.NUMERO_NOTA)) {
                nfse.setCancelada("N");
                nfse.setSerie("NFS-e");
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5300108Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5300108Dictionary.PRESTADOR_SERVICOS)) {
                nfse.setNumeroNota(content.get(i - 1));
                prestador.setNome(content.get(i + 3));

                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City5300108Dictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {

                    if (!cnpjExtracted) {
                        String cnpj = getCnpj(content.get(line));
                        if (cnpj != null){
                            cnpj = cnpj.replaceAll("[^0-9]", "");
                            prestador.setId(cnpj);
                            nfse.setPrestador(cnpj);

                            cnpjExtracted = true;
                        }
                    }

                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if (normalizedContent.startsWith(City5300108Dictionary.DATA_HORA_EMISSAO) && labelVisited.add(City5300108Dictionary.DATA_HORA_EMISSAO)) {
                int numberOfLines = i + 4;
                DateValidatorUsingDateTimeFormatter dateValidator = new DateValidatorUsingDateTimeFormatter(dateFormat);
                for (int line = i + 1; line <= numberOfLines; line++) {
                    if (dateValidator.isValid(content.get(line))) {
                        nfse.setDhEmissao(LocalDateTime.parse(content.get(line), dateFormat));
                        indexVisited.add(line);
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5300108Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5300108Dictionary.CODIGO_VERIFICACAO)) {
                int numberOfLines = i + 5;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    if (content.get(line).matches("^[A-Z0-9]+$")) {
                        nfse.setCodigoVerificacao(content.get(line));
                        indexVisited.add(line);
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5300108Dictionary.RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5300108Dictionary.RPS)) {
                if (TextSimilarityComparator.findSimilarity(City5300108Dictionary.LOCAL_SERVICOS, normalizeString(content.get(i + 4))) > THRESHOLD_COMPARISON) continue;
                nfse.setRpsNumero(content.get(i + 4));
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5300108Dictionary.RPS_SERIE, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5300108Dictionary.RPS_SERIE)) {
                if (TextSimilarityComparator.findSimilarity(City5300108Dictionary.LOCAL_SERVICOS, normalizeString(content.get(i + 3))) > THRESHOLD_COMPARISON) continue;
                if (TextSimilarityComparator.findSimilarity(City5300108Dictionary.LOCAL_SERVICOS, normalizeString(content.get(i + 4))) > THRESHOLD_COMPARISON) continue;
                if (TextSimilarityComparator.findSimilarity(City5300108Dictionary.LOCAL_SERVICOS, normalizeString(content.get(i + 5))) > THRESHOLD_COMPARISON) continue;
                nfse.setRpsSerie(content.get(i + 4));
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5300108Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5300108Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (!(normalizeString(content.get(line)).contains(City5300108Dictionary.INTERMEDIARIO))) {
                    String normalizeString = normalizeString(content.get(line));

                    if (!cnpjExtracted) {
                        String cnpj = getCnpj(content.get(line));
                        if (cnpj != null){
                            cnpj = cnpj.replaceAll("[^0-9]", "");
                            estabelecimento.setId(cnpj);
                            nfse.setEstabelecimento(cnpj);

                            cnpjExtracted = true;
                        }
                    }

                    if (normalizeString.startsWith(City5300108Dictionary.RAZAO_SOCIAL)) {
                        if (normalizeString.contains(":")) {
                            String[] strings = normalizeString.split(":");
                            String estabelecimentoNome;
                            if (strings.length > 1) {
                                estabelecimentoNome = strings[1];
                            } else {
                                estabelecimentoNome = content.get(line - 1) + " " + content.get(line + 1);
                            }
                            estabelecimento.setNome(estabelecimentoNome);
                        } else {
                            String[] strings = normalizeString.split("razao social");
                            String estabelecimentoNome;
                            if (strings.length > 1) {
                                estabelecimentoNome = strings[1];
                            } else {
                                estabelecimentoNome = content.get(line - 1) + " " + content.get(line + 1);
                            }
                            estabelecimento.setNome(estabelecimentoNome);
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



            if (TextSimilarityComparator.findSimilarity(City5300108Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5300108Dictionary.DISCRIMINACAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).startsWith(City5300108Dictionary.DISCRIMINACAO_SERVICOS_LIMITE))) {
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

            if (TextSimilarityComparator.findSimilarity(City5300108Dictionary.SERVICO_LC116, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5300108Dictionary.SERVICO_LC116)) {
                String codigoServico = getCodigoServico(content.get(i + 5));
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                    nfse.setServicoLC116(codigoServico);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5300108Dictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5300108Dictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5300108Dictionary.VALOR_SERVICO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5300108Dictionary.VALOR_SERVICO_NOTA)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5300108Dictionary.VALOR_DEDUCAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5300108Dictionary.VALOR_DEDUCAO)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5300108Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5300108Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5300108Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5300108Dictionary.ISS_RETIDO)) {
                if (content.get(i + 7).equals("Não")){
                    nfse.setIssRetido("N");
                } else {
                    nfse.setIssRetido("S");
                }
                indexVisited.add(i + 5);
                continue;
            }

            if (normalizedContent.startsWith(City5300108Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
                continue;
            }

            if (normalizedContent.startsWith(City5300108Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
                continue;
            }

            if (normalizedContent.startsWith(City5300108Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
                continue;
            }

            if (normalizedContent.startsWith(City5300108Dictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
                continue;
            }

            if (normalizedContent.startsWith(City5300108Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5300108Dictionary.VALOR_LIQUIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5300108Dictionary.VALOR_LIQUIDO)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.DISTRITO_FEDERAL.getCityCode(),
                        AvailableCities.DISTRITO_FEDERAL.getName(),
                        AvailableCities.DISTRITO_FEDERAL.getUf(),
                        null));
    }
}
