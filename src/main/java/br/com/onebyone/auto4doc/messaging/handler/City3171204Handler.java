package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3171204Dictionary;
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
public class City3171204Handler implements CityHandler{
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

            if (normalizedContent.startsWith(City3171204Dictionary.NOTA_FISCAL_SERVICOS) && labelVisited.add(City3171204Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City3171204Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3171204Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 2));
                nfse.setCancelada("N");
                indexVisited.add(i + 2);
                continue;
            }

            if (normalizedContent.contains(City3171204Dictionary.CODIGO_VERIFICACAO)) {
                String codigoAut = normalizedContent.split(": ")[1];
                nfse.setCodigoVerificacao(codigoAut);
                continue;
            }

            if (normalizedContent.contains(City3171204Dictionary.DATA_HORA_EMISSAO)) {
                try {
                    String dhEmisssao = normalizedContent.split(": ")[1];
                    nfse.setDhEmissao(LocalDateTime.parse(dhEmisssao, dateFormat));
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (normalizedContent.contains(City3171204Dictionary.NUMERO_RPS)) {
                String[] numeroRPS = normalizedContent.split(":");
                if (numeroRPS.length < 2) continue;
                nfse.setRpsNumero(numeroRPS[1].trim());
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3171204Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3171204Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3171204Dictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    String lineContent = ConvertValues.normalizeString(content.get(line));

                    if (lineContent.startsWith(City3171204Dictionary.RAZAO_SOCIAL)) {
                        String prestadorNome = content.get(line).split(":")[1].trim();
                        prestador.setNome(prestadorNome);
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

            if (TextSimilarityComparator.findSimilarity(City3171204Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3171204Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3171204Dictionary.DESCRICAO_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    String lineContent = ConvertValues.normalizeString(content.get(line));

                    if (lineContent.startsWith(City3171204Dictionary.RAZAO_SOCIAL)) {
                        String estabelecimentoNome = content.get(line).split(":")[1].trim();
                        estabelecimento.setNome(estabelecimentoNome);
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

            if ((TextSimilarityComparator.findSimilarity(City3171204Dictionary.DESCRICAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3171204Dictionary.DESCRICAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(TextSimilarityComparator.findSimilarity(City3171204Dictionary.DESCRICAO_SERVICOS_LIMITE, normalizeString(content.get(line))) > THRESHOLD_COMPARISON)) {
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

            if (normalizedContent.startsWith(City3171204Dictionary.CODIGO_SERVICO) && labelVisited.add(City3171204Dictionary.CODIGO_SERVICO)) {
                String codigoServico = getCodigoServico(content.get(i + 1));
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                    nfse.setServicoLC116(codigoServico);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3171204Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3171204Dictionary.ISS_RETIDO)) {
                if ("Não".equals(content.get(i + 4))) {
                    nfse.setIssRetido("N");
                } else {
                    nfse.setIssRetido("S");
                }
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3171204Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3171204Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3171204Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3171204Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3171204Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3171204Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3171204Dictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3171204Dictionary.IR)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3171204Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3171204Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3171204Dictionary.VALOR_TOTAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3171204Dictionary.VALOR_TOTAL_SERVICOS)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3171204Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3171204Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3171204Dictionary.ALIQUOTA_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3171204Dictionary.ALIQUOTA_ISS)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3171204Dictionary.ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3171204Dictionary.ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3171204Dictionary.VALOR_LIQUIDO_TOTAL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3171204Dictionary.VALOR_LIQUIDO_TOTAL)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.VESPASIANO.getCityCode(),
                        AvailableCities.VESPASIANO.getName(),
                        AvailableCities.VESPASIANO.getUf(),
                        null));
    }
}
