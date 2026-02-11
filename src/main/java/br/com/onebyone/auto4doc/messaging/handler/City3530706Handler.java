package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3151800Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City3530706Dictionary;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.normalizeString;

@Slf4j
public class City3530706Handler implements CityHandler{
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateTimeFormatter =
                new DateTimeFormatterBuilder().parseCaseInsensitive()
                        .appendPattern("dd/MM/yyyy")
                        .toFormatter();

        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3530706Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3530706Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (normalizedContent.startsWith(City3530706Dictionary.NUMERO_NOTA)) {
                String[] strings = content.get(i + 2).split(" ");
                nfse.setNumeroNota(strings[0]);
                nfse.setSerie(strings[1]);
                nfse.setCancelada("N");
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3530706Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3530706Dictionary.CODIGO_VERIFICACAO)) {
                nfse.setCodigoVerificacao(content.get(i + 1));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3530706Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3530706Dictionary.DATA_HORA_EMISSAO)) {
                try {
                    nfse.setDhEmissao(LocalDate.parse(content.get(i + 1), dateTimeFormatter).atStartOfDay());
                    indexVisited.add(i + 1);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3530706Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3530706Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3530706Dictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    String lineContent = normalizeString(content.get(line));
                    if (lineContent.startsWith(City3530706Dictionary.RAZAO_SOCIAL)) {
                        if (lineContent.contains(":")) {
                            String prestadorNome = content.get(line).split(":")[1];
                            prestador.setNome(prestadorNome);
                        } else {
                            String prestadorNome = content.get(line).split("Razão Social ")[1];
                            prestador.setNome(prestadorNome);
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

            if (TextSimilarityComparator.findSimilarity(City3530706Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3530706Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City3530706Dictionary.DESCRICAO_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON || line >= content.size()) {
                    String lineContent = normalizeString(content.get(line));
                    if (lineContent.startsWith(City3530706Dictionary.RAZAO_SOCIAL)) {
                        if (lineContent.contains(":")) {
                            String estabelecimentoNome = content.get(line).split(":")[1];
                            estabelecimento.setNome(estabelecimentoNome);
                        } else {
                            String estabelecimentoNome = content.get(line).split("Razão Social ")[1];
                            estabelecimento.setNome(estabelecimentoNome);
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

            if ((TextSimilarityComparator.findSimilarity(City3530706Dictionary.DESCRICAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3530706Dictionary.DESCRICAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).startsWith(City3530706Dictionary.DESCRICAO_SERVICOS_LIMITE))) {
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

            if (normalizedContent.startsWith(City3530706Dictionary.ISS_RETIDO) && labelVisited.add(City3530706Dictionary.ISS_RETIDO)) {
                if (content.get(i + 3).contains("Retido")) {
                    nfse.setIssRetido("S");
                } else if (content.get(i + 3).contains("Prestador")) {
                    nfse.setIssRetido("N");
                }
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3530706Dictionary.CODIGO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3530706Dictionary.CODIGO_SERVICO)) {
                String codigoServico = getCodigoServico(content.get(i + 1));
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                    nfse.setServicoLC116(codigoServico);
                }
                indexVisited.add(i + 1);
                continue;
            }

            if (normalizedContent.startsWith(City3530706Dictionary.OUTRAS_DEDUCOES)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 1)));
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 2)));
                nfse.setValorPis(convertValueToDouble(content.get(i + 3)));
                nfse.setValorCofins(convertValueToDouble(content.get(i + 4)));
                nfse.setValorCsll(convertValueToDouble(content.get(i + 5)));
                continue;
            }

            if (normalizedContent.startsWith(City3530706Dictionary.VALOR_TOTAL_DEDUCOES)) {
                if (TextSimilarityComparator.findSimilarity(City3530706Dictionary.ISS, normalizeString(content.get(i + 1))) > THRESHOLD_COMPARISON) {
                    nfse.setValorDeducao(convertValueToDouble(content.get(i + 2)));
                    nfse.setAliqIss(convertValueToDouble(content.get(i + 5), 4));
                    indexVisited.add(i + 2);
                    indexVisited.add(i + 5);
                    continue;
                }
                if (content.get(i + 3).equals("(%)")) {
                    nfse.setValorDeducao(convertValueToDouble(content.get(i + 5)));
                    indexVisited.add(i + 5);
                    continue;
                }
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (normalizedContent.startsWith(City3530706Dictionary.ALIQUOTA_ISS)) {
                if (content.get(i + 1).equals("(%)")) {
                    nfse.setAliqIss(convertValueToDouble(content.get(i + 5), 4));
                    indexVisited.add(i + 5);
                    continue;
                }
                nfse.setAliqIss(convertValueToDouble(content.get(i + 4), 4));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3530706Dictionary.ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3530706Dictionary.ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (normalizedContent.startsWith(City3530706Dictionary.VALOR_TOTAL)) {
                String valorNota = normalizedContent.split("r\\$")[1];
                nfse.setValorNota(convertValueToDouble(valorNota));
                nfse.setValorServico(convertValueToDouble(valorNota));
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.MOGI_GUACU.getCityCode(),
                        AvailableCities.MOGI_GUACU.getName(),
                        AvailableCities.MOGI_GUACU.getUf(),
                        null));
    }
}
