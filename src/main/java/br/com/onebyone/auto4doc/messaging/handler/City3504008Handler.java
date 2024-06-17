package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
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
public class City3504008Handler implements CityHandler{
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

            if (TextSimilarityComparator.findSimilarity(City3504008Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3504008Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City3504008Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3504008Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 1));
                nfse.setCancelada("N");
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3504008Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3504008Dictionary.CODIGO_VERIFICACAO)) {
                nfse.setCodigoVerificacao(content.get(i + 1));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3504008Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3504008Dictionary.DATA_HORA_EMISSAO)) {
                try {
                    String dataHoraString = content.get(i + 1).replace("às", "");
                    dataHoraString = dataHoraString.replaceAll("\\s+", " ");
                    nfse.setDhEmissao(LocalDateTime.parse(dataHoraString, dateFormat));
                    indexVisited.add(i + 1);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3504008Dictionary.NUMERO_RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3504008Dictionary.NUMERO_RPS)) {
                if (TextSimilarityComparator.findSimilarity(City3504008Dictionary.LIMITE, normalizeString(content.get(i + 6))) > THRESHOLD_COMPARISON) continue;
                nfse.setRpsNumero(content.get(i + 5));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3504008Dictionary.SERIE_RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3504008Dictionary.SERIE_RPS)) {
                if (TextSimilarityComparator.findSimilarity(City3504008Dictionary.LIMITE, normalizeString(content.get(i + 5))) > THRESHOLD_COMPARISON) continue;
                nfse.setRpsSerie(content.get(i + 5));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3504008Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3504008Dictionary.PRESTADOR_SERVICOS)) {
                int numberOfLines = i + 23;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    if (TextSimilarityComparator.findSimilarity(City3504008Dictionary.CPF_CNPJ_PRESTADOR,ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        String prestadorId = content.get(line + 6).replaceAll("[^0-9]", "");
                        prestador.setId(prestadorId);
                        nfse.setPrestador(prestadorId);
                        indexVisited.add(line + 6);
                    } else if (TextSimilarityComparator.findSimilarity(City3504008Dictionary.LOGRADOURO,ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        prestador.setNome(content.get(line - 1));
                        indexVisited.add(line - 1);
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3504008Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3504008Dictionary.TOMADOR_SERVICOS)) {
                int numberOfLines = i + 19;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    if (TextSimilarityComparator.findSimilarity(City3504008Dictionary.CPF_CNPJ_TOMADOR,ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        String estabelecimentoId = content.get(line + 4).replaceAll("[^0-9]", "");
                        estabelecimento.setId(estabelecimentoId);
                        nfse.setEstabelecimento(estabelecimentoId);
                        indexVisited.add(line + 4);
                    } else if (TextSimilarityComparator.findSimilarity(City3504008Dictionary.LOGRADOURO,ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        estabelecimento.setNome(content.get(line - 1));
                        indexVisited.add(line - 1);
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                }
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City3504008Dictionary.DESCRICAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3504008Dictionary.DESCRICAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).contains(City3504008Dictionary.DESCRICAO_SERVICOS_LIMITE))) {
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

            if (normalizedContent.startsWith(City3504008Dictionary.CODIGO_SERVICO_LC_116)) {
                if (normalizedContent.contains(";")) {
                    nfse.setServicoLC116(normalizedContent.split("; ")[1]);
                } else if (normalizedContent.contains(":")) {
                    nfse.setServicoLC116(normalizedContent.split(": ")[1]);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3504008Dictionary.ALIQUOTA_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3504008Dictionary.ALIQUOTA_ISS)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3504008Dictionary.CODIGO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3504008Dictionary.CODIGO_SERVICO)) {
                nfse.setServico(content.get(i + 6));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3504008Dictionary.VALOR_SERVICO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3504008Dictionary.VALOR_SERVICO_NOTA)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3504008Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3504008Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3504008Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3504008Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3504008Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3504008Dictionary.ISS_RETIDO)) {
                if (content.get(i + 7).endsWith("Não")) {
                    nfse.setIssRetido("N");
                } else {
                    nfse.setIssRetido("S");
                }
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3504008Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3504008Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3504008Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3504008Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3504008Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3504008Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3504008Dictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3504008Dictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3504008Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3504008Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (normalizedContent.startsWith(City3504008Dictionary.VALOR_LIQUIDO_NOTA)) {
                nfse.setValorNota(convertValueToDouble(normalizedContent.split(":")[1]));}
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.ASSIS.getCityCode(),
                        AvailableCities.ASSIS.getName(),
                        AvailableCities.ASSIS.getUf(),
                        null));
    }
}
