package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City2704302Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City3507506Dictionary;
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
public class City2704302Handler implements CityHandler{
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

            if (TextSimilarityComparator.findSimilarity(City2704302Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2704302Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City2704302Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2704302Dictionary.NUMERO_NOTA)) {
                if (content.get(i + 1).startsWith("PREFEITURA")) {
                    nfse.setNumeroNota(content.get(i + 2));
                    nfse.setCancelada("N");
                    indexVisited.add(i + 2);
                    continue;
                }
                nfse.setNumeroNota(content.get(i + 1));
                nfse.setCancelada("N");
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2704302Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2704302Dictionary.CODIGO_VERIFICACAO)) {
                if (TextSimilarityComparator.findSimilarity(City2704302Dictionary.NOTA_FISCAL_SERVICOS, normalizeString(content.get(i + 1))) > THRESHOLD_COMPARISON) {
                    nfse.setCodigoVerificacao(content.get(i + 2));
                    indexVisited.add(i + 2);
                    continue;
                }
                nfse.setCodigoVerificacao(content.get(i + 1));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2704302Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2704302Dictionary.DATA_HORA_EMISSAO)) {
                try {
                    nfse.setDhEmissao(LocalDateTime.parse(content.get(i + 1), dateFormat));
                    indexVisited.add(i + 1);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2704302Dictionary.NUMERO_RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2704302Dictionary.NUMERO_RPS)) {
                if (TextSimilarityComparator.findSimilarity(City2704302Dictionary.PRESTADOR_SERVICOS, normalizeString(content.get(i + 4))) > THRESHOLD_COMPARISON) continue;
                nfse.setRpsNumero(content.get(i + 4));
                nfse.setRpsSerie(content.get(i + 5));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2704302Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2704302Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City2704302Dictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    String lineContent = normalizeString(content.get(line));
                    if (lineContent.startsWith(City2704302Dictionary.RAZAO_SOCIAL)) {
                        String[] razaoSocial = content.get(line).split(":");
                        if (razaoSocial.length > 1) {
                            prestador.setNome(razaoSocial[1]);
                        } else {
                            prestador.setNome(content.get(line + 1));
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

            if (TextSimilarityComparator.findSimilarity(City2704302Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2704302Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City2704302Dictionary.CODIGO_SERVICO, normalizedContent) < THRESHOLD_COMPARISON) {
                    String lineContent = normalizeString(content.get(line));
                    if (lineContent.startsWith(City2704302Dictionary.RAZAO_SOCIAL)) {
                        String[] razaoSocial = content.get(line).split(":");
                        if (razaoSocial.length > 1) {
                            estabelecimento.setNome(razaoSocial[1]);
                        } else {
                            estabelecimento.setNome(content.get(line + 1));
                        }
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

            if (TextSimilarityComparator.findSimilarity(City2704302Dictionary.CODIGO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2704302Dictionary.CODIGO_SERVICO)) {
                String codigoServico = content.get(i + 1).split("/")[0];
                nfse.setServico(getCodigoServico(codigoServico));
                nfse.setServicoLC116(getCodigoServico(codigoServico));
                indexVisited.add(i + 1);
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City2704302Dictionary.DESCRICAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City2704302Dictionary.DESCRICAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).startsWith(City2704302Dictionary.DESCRICAO_SERVICOS_LIMITE))) {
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

            if (TextSimilarityComparator.findSimilarity(City2704302Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2704302Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 9)));
                indexVisited.add(i + 9);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2704302Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2704302Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 9)));
                indexVisited.add(i + 9);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2704302Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2704302Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 9)));
                indexVisited.add(i + 9);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2704302Dictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2704302Dictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 9)));
                indexVisited.add(i + 9);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2704302Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2704302Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 9)));
                indexVisited.add(i + 9);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2704302Dictionary.VALOR_SERVICO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2704302Dictionary.VALOR_SERVICO_NOTA)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2704302Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2704302Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2704302Dictionary.ALIQUOTA_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2704302Dictionary.ALIQUOTA_ISS)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2704302Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2704302Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2704302Dictionary.VALOR_IBS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2704302Dictionary.VALOR_IBS)) {
                nfse.setValorIbs(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2704302Dictionary.VALOR_CBS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2704302Dictionary.VALOR_CBS)) {
                nfse.setValorCbs(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2704302Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2704302Dictionary.ISS_RETIDO)) {
                if ("() Sim (X) Não".equals(content.get(i + 1))) {
                    nfse.setIssRetido("N");
                } else if ("(X) Sim () Não".equals(content.get(i + 1))) {
                    nfse.setIssRetido("S");
                }
                indexVisited.add(i + 1);
            }

            if (TextSimilarityComparator.findSimilarity(City2704302Dictionary.VALOR_LIQUIDO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2704302Dictionary.VALOR_LIQUIDO_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.MACEIO.getCityCode(),
                        AvailableCities.MACEIO.getName(),
                        AvailableCities.MACEIO.getUf(),
                        null));
    }
}
