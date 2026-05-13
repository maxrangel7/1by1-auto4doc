package br.com.onebyone.auto4doc.messaging.handler.nfse;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.nfse.City3539103Dictionary;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.normalizeString;

@Slf4j
public class City3539103Handler implements CityHandler {
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, AgenteEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3539103Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3539103Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City3539103Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3539103Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 1));
                indexVisited.add(i + 1);
                continue;
            }

            if (normalizedContent.startsWith(City3539103Dictionary.SERIE_NOTA)) {
                String[] serieLine = content.get(i).split(" ");
                if (serieLine.length > 1) {
                    nfse.setSerie(serieLine[1]);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3539103Dictionary.NUMERO_RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3539103Dictionary.NUMERO_RPS)) {
                nfse.setRpsNumero(content.get(i + 1));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3539103Dictionary.SERIE_RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3539103Dictionary.SERIE_RPS)) {
                nfse.setRpsSerie(content.get(i + 1));
                indexVisited.add(i + 1);
                continue;
            }

            if (normalizedContent.startsWith(City3539103Dictionary.DATA_HORA_EMISSAO) && labelVisited.add(City3539103Dictionary.DATA_HORA_EMISSAO)) {
                String[] dataEmissao = normalizedContent.split(":");
                if (dataEmissao.length > 1) {
                    try {
                        nfse.setDhEmissao(LocalDate.parse(normalizedContent.split(": ")[1], dateFormat).atStartOfDay());
                    } catch (Exception e) {
                        log.error(e.getMessage());
                    }
                } else {
                    try {
                        nfse.setDhEmissao(LocalDate.parse(content.get(i + 1), dateFormat).atStartOfDay());
                        indexVisited.add(i + 1);
                    } catch (Exception e) {
                        log.error(e.getMessage());
                    }
                }
                continue;
            }

            if (normalizedContent.startsWith(City3539103Dictionary.CODIGO_VERIFICACAO) && labelVisited.add(City3539103Dictionary.CODIGO_VERIFICACAO)) {
                String[] codigoVerificacao = normalizedContent.split(":");
                if (codigoVerificacao.length > 1) {
                    nfse.setCodigoVerificacao(normalizedContent.split(": ")[1]);
                } else {
                    nfse.setCodigoVerificacao(content.get(i + 1));
                    indexVisited.add(i + 1);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3539103Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3539103Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3539103Dictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    String normalizedString = normalizeString(content.get(line));

                    if (!cnpjExtracted) {
                        String cnpj = getCnpj(content.get(line));
                        if (cnpj != null){
                            cnpj = cnpj.replaceAll("[^0-9]", "");
                            prestador.setId(cnpj);
                            nfse.setPrestador(cnpj);

                            cnpjExtracted = true;
                        }
                    }

                    if (normalizedString.startsWith(City3539103Dictionary.RAZAO_SOCIAL)) {
                        prestador.setNome(content.get(line).split(":")[1]);
                    }

                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3539103Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3539103Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3539103Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON || line >= content.size()) {
                    String normalizedString = normalizeString(content.get(line));
                    if (normalizedString.startsWith(City3539103Dictionary.RAZAO_SOCIAL)) {
                        String[] razaoSocial = content.get(line).split(":");
                        if (razaoSocial.length > 1) {
                            estabelecimento.setNome(content.get(line).split(":")[1].stripLeading());
                        } else {
                            estabelecimento.setNome(content.get(line + 1));
                        }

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

            if ((TextSimilarityComparator.findSimilarity(City3539103Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3539103Dictionary.DISCRIMINACAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (TextSimilarityComparator.findSimilarity(City3539103Dictionary.ITEM, normalizeString(content.get(line))) < THRESHOLD_COMPARISON) {
                    // Get ordem compra
                    OrdemCompra ordemCompra = getOrdemCompra(content.get(line));
                    if (ordemCompra != null) {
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

            if (TextSimilarityComparator.findSimilarity(City3539103Dictionary.VALOR_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3539103Dictionary.VALOR_SERVICO)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3539103Dictionary.VALOR_LIQUIDO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3539103Dictionary.VALOR_LIQUIDO_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3539103Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3539103Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3539103Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3539103Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3539103Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3539103Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3539103Dictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3539103Dictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3539103Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3539103Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3539103Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3539103Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3539103Dictionary.ALIQUOTA_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3539103Dictionary.ALIQUOTA_ISS)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 6), 4));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3539103Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3539103Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (normalizedContent.startsWith(City3539103Dictionary.ISS_RETIDO)) {
                nfse.setIssRetido(normalizedContent.split(" ")[1].equals("retido") ? "S" : "N");
                continue;
            }

            if (normalizedContent.startsWith(City3539103Dictionary.SERVICO)) {
                String codigoServico = getCodigoServico(normalizedContent);
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                    nfse.setServicoLC116(codigoServico);
                }
            }
        }
        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.PIRAPORA_BOM_JESUS.getCityCode(),
                        AvailableCities.PIRAPORA_BOM_JESUS.getName(),
                        AvailableCities.PIRAPORA_BOM_JESUS.getUf(),
                        null));
    }
}
