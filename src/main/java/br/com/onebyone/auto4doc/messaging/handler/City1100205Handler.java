package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City1100205Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City3151800Dictionary;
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
public class City1100205Handler implements CityHandler{
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        prestador.setNome(content.get(0));

        boolean isInvoice = false;

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1100205Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1100205Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (normalizedContent.startsWith(City1100205Dictionary.CODIGO_VERIFICACAO)) {
                nfse.setCodigoVerificacao(normalizedContent.split(": ")[1]);
                continue;
            }
            if (normalizedContent.startsWith(City1100205Dictionary.DATA_HORA_EMISSAO)) {
                nfse.setDhEmissao(LocalDateTime.parse(normalizedContent.split("emitido em ")[1], dateFormat));
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1100205Dictionary.NUMERO_RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1100205Dictionary.NUMERO_RPS)) {
                if (TextSimilarityComparator.findSimilarity(City1100205Dictionary.TIPO_RECOLHIMENTO, normalizeString(content.get(i + 1))) > THRESHOLD_COMPARISON) continue;
                nfse.setRpsNumero(content.get(i + 1));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1100205Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1100205Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 1));
                nfse.setCancelada("N");
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1100205Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1100205Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City1100205Dictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    String lineContent = normalizeString(content.get(line));
                    if (lineContent.startsWith(City1100205Dictionary.RAZAO_SOCIAL)) {
                        prestador.setNome(content.get(line).split(": ")[1]);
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

            if (TextSimilarityComparator.findSimilarity(City1100205Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1100205Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City1100205Dictionary.CODIGO_SERVICO, normalizedContent) < THRESHOLD_COMPARISON || line >= content.size()) {
                    String lineContent = normalizeString(content.get(line));
                    if (lineContent.startsWith(City1100205Dictionary.RAZAO_SOCIAL)) {
                        estabelecimento.setNome(content.get(line).split(": ")[1]);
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

            if (TextSimilarityComparator.findSimilarity(City1100205Dictionary.CODIGO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1100205Dictionary.CODIGO_SERVICO)) {
                String codigoServico = getCodigoServico(content.get(i + 1));
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                    nfse.setServicoLC116(codigoServico);
                }
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1100205Dictionary.DESCRICAO_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1100205Dictionary.DESCRICAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                String lineContent = normalizeString(content.get(line));
                while (!(normalizeString(content.get(line)).contains(City1100205Dictionary.OBSERVACAO))) {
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

            if (TextSimilarityComparator.findSimilarity(City1100205Dictionary.VALOR_SERVICO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1100205Dictionary.VALOR_SERVICO_NOTA)) {
                if (TextSimilarityComparator.findSimilarity(City1100205Dictionary.DESCONTO, normalizeString(content.get(i + 2))) > THRESHOLD_COMPARISON) {
                    nfse.setValorServico(convertValueToDouble(content.get(i + 6)));
                    indexVisited.add(i + 6);
                    continue;
                } if (content.get(i + 9).contains("(R$)")) {
                    nfse.setValorServico(convertValueToDouble(content.get(i + 10)));
                    indexVisited.add(i + 10);
                    continue;
                }
                nfse.setValorServico(convertValueToDouble(content.get(i + 9)));
                indexVisited.add(i + 9);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1100205Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1100205Dictionary.VALOR_TOTAL_DEDUCOES)) {
                if (TextSimilarityComparator.findSimilarity(City1100205Dictionary.DESCONTO, normalizeString(content.get(i + 1))) > THRESHOLD_COMPARISON) {
                    nfse.setValorDeducao(convertValueToDouble(content.get(i + 6)));
                    indexVisited.add(i + 6);
                    continue;
                } else if (content.get(i + 8).contains("(R$)")) {
                    nfse.setValorDeducao(convertValueToDouble(content.get(i + 10)));
                    indexVisited.add(i + 10);
                    continue;
                }
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 9)));
                indexVisited.add(i + 9);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1100205Dictionary.ALIQUOTA_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1100205Dictionary.ALIQUOTA_ISS)) {
                if (TextSimilarityComparator.findSimilarity(City1100205Dictionary.DESCONTO, normalizeString(content.get(i - 2))) > THRESHOLD_COMPARISON) {
                    nfse.setAliqIss(convertValueToDouble(content.get(i + 6)));
                    indexVisited.add(i + 6);
                    continue;
                }
                nfse.setAliqIss(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1100205Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1100205Dictionary.VALOR_ISS)) {
                if (TextSimilarityComparator.findSimilarity(City1100205Dictionary.DESCONTO, normalizeString(content.get(i - 3))) > THRESHOLD_COMPARISON) {
                    nfse.setValorIss(convertValueToDouble(content.get(i + 6)));
                    indexVisited.add(i + 6);
                    continue;
                }
                nfse.setValorIss(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1100205Dictionary.VALOR_LIQUIDO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1100205Dictionary.VALOR_LIQUIDO_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 15)));
                indexVisited.add(i + 15);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1100205Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1100205Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1100205Dictionary.IRRF, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1100205Dictionary.IRRF)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1100205Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1100205Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1100205Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1100205Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City1100205Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City1100205Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.PORTO_VELHO.getCityCode(),
                        AvailableCities.PORTO_VELHO.getName(),
                        AvailableCities.PORTO_VELHO.getUf(),
                        null));
    }
}
