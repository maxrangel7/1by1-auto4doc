package br.com.onebyone.auto4doc.messaging.handler.nfse;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.nfse.City1501402OldDictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.nfse.City3504008Dictionary;
import br.com.onebyone.auto4doc.messaging.handler.ConvertValues;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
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
public class City1501402OldHandler implements CityHandler{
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

            if (TextSimilarityComparator.findSimilarity(City1501402OldDictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1501402OldDictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City1501402OldDictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1501402OldDictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 2));
                nfse.setCancelada("N");
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1501402OldDictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1501402OldDictionary.DATA_HORA_EMISSAO)) {
                try {
                    nfse.setDhEmissao(LocalDateTime.parse(content.get(i + 2), dateFormat));
                    indexVisited.add(i + 2);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1501402OldDictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1501402OldDictionary.CODIGO_VERIFICACAO)) {
                nfse.setCodigoVerificacao(content.get(i + 1));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1501402OldDictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1501402OldDictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City1501402OldDictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    String lineContent = normalizeString(content.get(line));

                    if (lineContent.startsWith(City1501402OldDictionary.RAZAO_SOCIAL)) {
                        if (content.get(line).contains(":")) {
                            String[] razaoSocial = content.get(line).split(":");
                            if (razaoSocial.length > 1) {
                                String prestadorName = content.get(line).split(":")[1];
                                prestador.setNome(prestadorName);
                            } else {
                                String prestadorName = content.get(line + 1);
                                prestador.setNome(prestadorName);
                            }

                        } else {
                            String[] razaoSocial = content.get(line).split("Social");
                            if (razaoSocial.length > 1) {
                                String prestadorName = content.get(line).split("Social")[1];
                                prestador.setNome(prestadorName);
                            } else {
                                String prestadorName = content.get(line + 1);
                                prestador.setNome(prestadorName);
                            }
                        }
                    }

                    if (!cnpjExtracted) {
                        String cnpj = getCnpj(content.get(line));
                        if (cnpj != null){
                            cnpj = cnpj.replaceAll("[^0-9]", "");
                            prestador.setId(cnpj);
                            nfse.setPrestador(cnpj);

                            cnpjExtracted = true;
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

            if (TextSimilarityComparator.findSimilarity(City1501402OldDictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1501402OldDictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City1501402OldDictionary.DESCRICAO_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    String lineContent = normalizeString(content.get(line));

                    if (lineContent.startsWith(City1501402OldDictionary.RAZAO_SOCIAL)) {
                        if (content.get(line).contains(":")) {
                            String[] razaoSocial = content.get(line).split(":");
                            if (razaoSocial.length > 1) {
                                String estabelecimentoName = content.get(line).split(":")[1];
                                estabelecimento.setNome(estabelecimentoName);
                            } else {
                                String estabelecimentoName = content.get(line + 1);
                                estabelecimento.setNome(estabelecimentoName);
                            }

                        } else {
                            String[] razaoSocial = content.get(line).split("Social");
                            if (razaoSocial.length > 1) {
                                String estabelecimentoName = content.get(line).split("Social")[1];
                                estabelecimento.setNome(estabelecimentoName);
                            } else {
                                String estabelecimentoName = content.get(line + 1);
                                estabelecimento.setNome(estabelecimentoName);
                            }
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

                    if (TextSimilarityComparator.findSimilarity(City3504008Dictionary.LOGRADOURO, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        estabelecimento.setNome(content.get(line - 1));
                        indexVisited.add(line - 1);
                    }

                    indexVisited.add(line);

                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City1501402OldDictionary.DESCRICAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City1501402OldDictionary.DESCRICAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).contains(City1501402OldDictionary.TRIBUTAVEL))) {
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

            if (TextSimilarityComparator.findSimilarity(City1501402OldDictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1501402OldDictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1501402OldDictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1501402OldDictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1501402OldDictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1501402OldDictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1501402OldDictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1501402OldDictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1501402OldDictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1501402OldDictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (normalizedContent.startsWith(City1501402OldDictionary.VALOR_TOTAL_NOTA)) {
                String valorNota = normalizedContent.split("=")[1];
                nfse.setValorServico(convertValueToDouble(valorNota));
                nfse.setValorNota(convertValueToDouble(valorNota));
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1501402OldDictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1501402OldDictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1501402OldDictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1501402OldDictionary.ALIQUOTA_ISSQN)) {
                if (TextSimilarityComparator.findSimilarity(City1501402OldDictionary.OUTRAS_INFORMACOES, normalizeString(content.get(i + 4))) > THRESHOLD_COMPARISON) continue;
                if (TextSimilarityComparator.findSimilarity(City1501402OldDictionary.COMPETENCIA, normalizeString(content.get(i + 4))) > THRESHOLD_COMPARISON) continue;
                nfse.setAliqIss(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1501402OldDictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1501402OldDictionary.VALOR_ISS)) {
                if (TextSimilarityComparator.findSimilarity(City1501402OldDictionary.OUTRAS_INFORMACOES, normalizeString(content.get(i + 4))) > THRESHOLD_COMPARISON) continue;
                if (TextSimilarityComparator.findSimilarity(City1501402OldDictionary.COMPETENCIA, normalizeString(content.get(i + 4))) > THRESHOLD_COMPARISON) continue;
                nfse.setValorIss(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 1);
                continue;
            }

            if (normalizedContent.startsWith(City1501402OldDictionary.CODIGO_SERVICO)) {
                String codigoServico = getCodigoServico(content.get(i + 1));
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
                        AvailableCities.BELEM.getCityCode(),
                        AvailableCities.BELEM.getName(),
                        AvailableCities.BELEM.getUf(),
                        null));
    }
}
