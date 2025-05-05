package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3303906Dictionary;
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
public class City3303906Handler implements CityHandler{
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

            if (TextSimilarityComparator.findSimilarity(City3303906Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3303906Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City3303906Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3303906Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 1));
                nfse.setCancelada("N");
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3303906Dictionary.NUMERO_RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3303906Dictionary.NUMERO_RPS)) {
                if (content.get(i + 2).contains("SECRETARIA")) continue;
                nfse.setRpsNumero(content.get(i + 2));
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3303906Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3303906Dictionary.DATA_HORA_EMISSAO)) {
                try {
                    nfse.setDhEmissao(LocalDateTime.parse(content.get(i + 1), dateFormat));
                    indexVisited.add(i + 1);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3303906Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3303906Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3303906Dictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    if (TextSimilarityComparator.findSimilarity(City3303906Dictionary.RAZAO_SOCIAL_PRESTADOR, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        prestador.setNome(content.get(line + 2));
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

            if (TextSimilarityComparator.findSimilarity(City3303906Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3303906Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3303906Dictionary.DESCRICAO_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    if (TextSimilarityComparator.findSimilarity(City3303906Dictionary.RAZAO_SOCIAL_TOMADOR, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        estabelecimento.setNome(content.get(line + 1));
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

            if ((TextSimilarityComparator.findSimilarity(City3303906Dictionary.DESCRICAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3303906Dictionary.DESCRICAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).contains(City3303906Dictionary.DESCRICAO_SERVICOS_LIMITE))) {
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

            if (TextSimilarityComparator.findSimilarity(City3303906Dictionary.VALOR_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3303906Dictionary.VALOR_SERVICO)) {
                if (convertValueToDouble(content.get(i + 1)) > 1) {
                    nfse.setValorServico(convertValueToDouble(content.get(i + 1)));
                    indexVisited.add(i + 1);
                } else {
                    nfse.setValorServico(convertValueToDouble(content.get(i + 2)));
                    indexVisited.add(i + 2);
                }
                continue;
            }


            if (TextSimilarityComparator.findSimilarity(City3303906Dictionary.VALOR_LIQUIDO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3303906Dictionary.VALOR_LIQUIDO_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 19)));
                indexVisited.add(i + 19);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3303906Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3303906Dictionary.ISS_RETIDO)) {
                if ("NÃO".equals(content.get(i + 9))) {
                    nfse.setIssRetido("N");
                } else {
                    nfse.setIssRetido("S");
                }
                indexVisited.add(i + 9);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3303906Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3303906Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 9)));
                indexVisited.add(i + 9);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3303906Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3303906Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 9)));
                indexVisited.add(i + 9);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3303906Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3303906Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 9)));
                indexVisited.add(i + 9);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3303906Dictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3303906Dictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 9)));
                indexVisited.add(i + 9);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3303906Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3303906Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 9)));
                indexVisited.add(i + 9);
                continue;
            }

            if (normalizedContent.startsWith(City3303906Dictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 9), 4));
                indexVisited.add(i + 9);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3303906Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3303906Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 9)));
                indexVisited.add(i + 9);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3303906Dictionary.CODIGO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3303906Dictionary.CODIGO_SERVICO)) {
                String codigoServico = getCodigoServico(content.get(i + 1));
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                    nfse.setServicoLC116(codigoServico);
                }
                indexVisited.add(i + 1);
                continue;
            }

            if (normalizedContent.startsWith(City3303906Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (normalizedContent.startsWith(City3303906Dictionary.CODIGO_VERIFICACAO)) {
                String codigo = normalizedContent.split("codigo de validacao ")[1];
                if (codigo.contains("-")) {
                    nfse.setCodigoVerificacao(codigo.replaceAll("- ", ""));
                } else {
                    nfse.setCodigoVerificacao(codigo);

                }
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.PETROPOLIS.getCityCode(),
                        AvailableCities.PETROPOLIS.getName(),
                        AvailableCities.PETROPOLIS.getUf(),
                        null));
    }
}
