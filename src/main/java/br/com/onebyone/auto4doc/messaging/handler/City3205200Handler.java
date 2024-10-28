package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3205200Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City3504008Dictionary;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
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
public class City3205200Handler implements CityHandler{
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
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

            if (TextSimilarityComparator.findSimilarity(City3205200Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3205200Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City3205200Dictionary.NUMERO_RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3205200Dictionary.NUMERO_RPS)) {
                if (TextSimilarityComparator.findSimilarity(City3205200Dictionary.INSCRICAO_ESTADUAL, normalizeString(content.get(i + 10))) > THRESHOLD_COMPARISON) continue;
                nfse.setRpsNumero(content.get(i + 3));
                indexVisited.add(i + 3);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3205200Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3205200Dictionary.NUMERO_NOTA)) {
                if (TextSimilarityComparator.findSimilarity(City3205200Dictionary.INSCRICAO_ESTADUAL, normalizeString(content.get(i + 8))) > THRESHOLD_COMPARISON) {
                    nfse.setNumeroNota(content.get(i + 2));
                    nfse.setCancelada("N");
                    indexVisited.add(i + 2);
                    continue;
                }
                if (TextSimilarityComparator.findSimilarity(City3205200Dictionary.INSCRICAO_ESTADUAL, normalizeString(content.get(i + 9))) > THRESHOLD_COMPARISON) {
                    nfse.setNumeroNota(content.get(i + 2));
                    nfse.setCancelada("N");
                    indexVisited.add(i + 2);
                    continue;
                }
                nfse.setNumeroNota(content.get(i + 3));
                nfse.setCancelada("N");
                indexVisited.add(i + 3);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3205200Dictionary.DATA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3205200Dictionary.DATA_EMISSAO)) {
                if (TextSimilarityComparator.findSimilarity(City3205200Dictionary.INSCRICAO_ESTADUAL, normalizeString(content.get(i + 7))) > THRESHOLD_COMPARISON) {
                    try {
                        nfse.setDhEmissao(LocalDate.parse(content.get(i + 2).replaceAll("^\\s+", ""), dateFormat).atStartOfDay());
                        indexVisited.add(i + 2);

                        prestador.setNome(content.get(i + 3));
                        indexVisited.add(i + 3);
                    } catch (Exception e) {
                        log.error(e.getMessage());
                    }
                    continue;
                }
                if (TextSimilarityComparator.findSimilarity(City3205200Dictionary.INSCRICAO_ESTADUAL, normalizeString(content.get(i + 8))) > THRESHOLD_COMPARISON) {
                    try {
                        nfse.setDhEmissao(LocalDate.parse(content.get(i + 2).replaceAll("^\\s+", ""), dateFormat).atStartOfDay());
                        indexVisited.add(i + 2);

                        prestador.setNome(content.get(i + 3));
                        indexVisited.add(i + 3);
                    } catch (Exception e) {
                        log.error(e.getMessage());
                    }
                    continue;
                }
                try {
                    nfse.setDhEmissao(LocalDate.parse(content.get(i + 3).replaceAll("^\\s+", ""), dateFormat).atStartOfDay());
                    indexVisited.add(i + 3);

                    prestador.setNome(content.get(i + 4));
                    indexVisited.add(i + 4);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (normalizedContent.startsWith(City3205200Dictionary.CPF_CNPJ)) {
                String cnpj = getCnpj(normalizedContent);
                if (cnpj != null){
                    cnpj = cnpj.replaceAll("[^0-9]", "");
                    prestador.setId(cnpj);
                    nfse.setPrestador(cnpj);
                }
                continue;
            }

            if (normalizedContent.startsWith(City3205200Dictionary.CODIGO_SERVICO_LC116)) {
                String codigoServico = getCodigoServico(normalizedContent);
                if (codigoServico != null){
                    nfse.setServicoLC116(codigoServico);
                }
                continue;
            }

            if (normalizedContent.startsWith(City3205200Dictionary.CODIGO_SERVICO)) {
                String codigoServico = normalizedContent.replaceAll("[^0-9]", "");
                String servicoMunicipio = getCodigoServico(codigoServico);
                if (servicoMunicipio != null){
                    nfse.setServico(servicoMunicipio);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3205200Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3205200Dictionary.TOMADOR_SERVICOS)) {
                estabelecimento.setNome(content.get(i + 1));
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3205200Dictionary.DESCRICAO_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {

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

            if ((TextSimilarityComparator.findSimilarity(City3205200Dictionary.DESCRICAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3205200Dictionary.DESCRICAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).contains(City3205200Dictionary.DESCRICAO_SERVICOS_LIMITE))) {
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

            if (TextSimilarityComparator.findSimilarity(City3205200Dictionary.VALOR_SERVICO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3205200Dictionary.VALOR_SERVICO_NOTA)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 1)));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3205200Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3205200Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 1)));
                nfse.setAliqIss(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 1);
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3205200Dictionary.VALOR_LIQUIDO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3205200Dictionary.VALOR_LIQUIDO_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 16)));
                indexVisited.add(i + 16);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3205200Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3205200Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
                continue;
            }
            if (TextSimilarityComparator.findSimilarity(City3205200Dictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3205200Dictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3205200Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3205200Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3205200Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3205200Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3205200Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3205200Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3205200Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3205200Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
                continue;
            }

            if (normalizedContent.startsWith(City3205200Dictionary.CODIGO_VERIFICACAO)) {
                nfse.setCodigoVerificacao(normalizedContent.split(": ")[1]);
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.VILA_VELHA.getCityCode(),
                        AvailableCities.VILA_VELHA.getName(),
                        AvailableCities.VILA_VELHA.getUf(),
                        null));
    }
}
