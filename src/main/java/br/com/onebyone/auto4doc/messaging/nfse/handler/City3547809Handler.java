package br.com.onebyone.auto4doc.messaging.nfse.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.nfse.dictionary.City3547809Dictionary;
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
public class City3547809Handler implements CityHandler{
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

            if (normalizedContent.startsWith(City3547809Dictionary.NOTA_FISCAL_SERVICOS) && labelVisited.add(City3547809Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City3547809Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547809Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 1));
                nfse.setCancelada("N");
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3547809Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547809Dictionary.CODIGO_VERIFICACAO)) {
                int index = i + 2;
                while (index < content.size()) {
                    if (content.get(index).matches("^[A-Za-z0-9]+$")) {
                        nfse.setCodigoVerificacao(content.get(index));
                        indexVisited.add(index);
                        break;
                    }
                    index++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3547809Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547809Dictionary.DATA_HORA_EMISSAO)) {
                int numberOfLines = i + 4;
                DateValidatorUsingDateTimeFormatter dateValidator = new DateValidatorUsingDateTimeFormatter(dateFormat);
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String stringDhEmissao = content.get(line);
                    if (dateValidator.isValid(stringDhEmissao)) {
                        nfse.setDhEmissao(LocalDateTime.parse(stringDhEmissao, dateFormat));
                        indexVisited.add(line);
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3547809Dictionary.NUMERO_RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547809Dictionary.NUMERO_RPS)) {
                if (TextSimilarityComparator.findSimilarity(City3547809Dictionary.PRESTADOR_SERVICOS, normalizeString(content.get(i + 4))) > THRESHOLD_COMPARISON ) continue;
                if (TextSimilarityComparator.findSimilarity(City3547809Dictionary.PRESTADOR_SERVICOS, normalizeString(content.get(i + 5))) > THRESHOLD_COMPARISON ) continue;
                nfse.setRpsNumero(content.get(i + 4));
                nfse.setRpsSerie(content.get(i + 5));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3547809Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547809Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3547809Dictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    String lineContent = normalizeString(content.get(line));
                    if (lineContent.startsWith(City3547809Dictionary.RAZAO_SOCIAL)) {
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

            if (TextSimilarityComparator.findSimilarity(City3547809Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547809Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3547809Dictionary.CODIGO_SERVICO, normalizedContent) < THRESHOLD_COMPARISON) {
                    String lineContent = normalizeString(content.get(line));
                    if (lineContent.startsWith(City3547809Dictionary.RAZAO_SOCIAL)) {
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

            if (TextSimilarityComparator.findSimilarity(City3547809Dictionary.CODIGO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547809Dictionary.CODIGO_SERVICO)) {
                String codigoServico = content.get(i + 1).split("/")[0];
                nfse.setServico(getCodigoServico(codigoServico).trim());
                nfse.setServicoLC116(getCodigoServico(codigoServico).trim());
                indexVisited.add(i + 1);
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City3547809Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3547809Dictionary.DISCRIMINACAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).contains(City3547809Dictionary.DISCRIMINACAO_SERVICOS_LIMITE))) {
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

            if (TextSimilarityComparator.findSimilarity(City3547809Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547809Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 12)));
                indexVisited.add(i + 12);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3547809Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547809Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 12)));
                indexVisited.add(i + 12);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3547809Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547809Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 12)));
                indexVisited.add(i + 12);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3547809Dictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547809Dictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 12)));
                indexVisited.add(i + 12);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3547809Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547809Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 12)));
                indexVisited.add(i + 12);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3547809Dictionary.VALOR_SERVICO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547809Dictionary.VALOR_SERVICO_NOTA)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3547809Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547809Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3547809Dictionary.ALIQUOTA_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547809Dictionary.ALIQUOTA_ISS)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3547809Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547809Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3547809Dictionary.IBS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547809Dictionary.IBS)) {
                nfse.setValorIbs(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3547809Dictionary.CBS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547809Dictionary.CBS)) {
                nfse.setValorCbs(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3547809Dictionary.VALOR_LIQUIDO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547809Dictionary.VALOR_LIQUIDO_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3547809Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3547809Dictionary.ISS_RETIDO)) {
                if ("() Sim (X) Não".equals(content.get(i + 1))) {
                    nfse.setIssRetido("N");
                } else if ("(X) Sim () Não".equals(content.get(i + 1))) {
                    nfse.setIssRetido("S");
                }
                indexVisited.add(i + 1);
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.SANTO_ANDRE.getCityCode(),
                        AvailableCities.SANTO_ANDRE.getName(),
                        AvailableCities.SANTO_ANDRE.getUf(),
                        null));
    }
}

