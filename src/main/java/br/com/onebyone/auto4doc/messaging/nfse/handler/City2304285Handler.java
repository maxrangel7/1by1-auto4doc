package br.com.onebyone.auto4doc.messaging.nfse.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.nfse.dictionary.City2304285Dictionary;
import br.com.onebyone.auto4doc.messaging.model.ConvertValues;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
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
public class City2304285Handler implements CityHandler{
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

            if (normalizedContent.startsWith(City2304285Dictionary.NOTA_FISCAL_SERVICOS) && labelVisited.add(City2304285Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (normalizedContent.startsWith(City2304285Dictionary.CODIGO_VERIFICACAO) && labelVisited.add(City2304285Dictionary.CODIGO_VERIFICACAO)) {
                nfse.setCodigoVerificacao(normalizedContent.split(":")[1].trim());
                continue;
            }

            if (normalizedContent.startsWith(City2304285Dictionary.DATA_HORA_EMISSAO) && labelVisited.add(City2304285Dictionary.DATA_HORA_EMISSAO)) {
                try {
                    if (normalizedContent.split("emitido em").length > 1) {
                        String dataEmissao = normalizedContent.split("emitido em")[1].trim();
                        nfse.setDhEmissao(LocalDateTime.parse(dataEmissao, dateFormat));
                    } else {
                        nfse.setDhEmissao(LocalDateTime.parse(content.get(i + 1), dateFormat));
                        indexVisited.add(i + 1);
                    }
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
            }

            if (TextSimilarityComparator.findSimilarity(City2304285Dictionary.NUMERO_RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2304285Dictionary.NUMERO_RPS)) {
                if (content.get(i + 6).contains("Pequeno") || content.get(i + 6).contains("Tipo")) continue;
                nfse.setRpsNumero(content.get(i + 6));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2304285Dictionary.SERIE_RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2304285Dictionary.SERIE_RPS)) {
                if (content.get(i + 6).contains("Simples") || content.get(i + 6).contains("Tipo")) continue;
                nfse.setRpsSerie(content.get(i + 6));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2304285Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2304285Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 1));
                nfse.setCancelada("N");
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2304285Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2304285Dictionary.ISS_RETIDO)) {
                if (content.get(i + 5).contains("Não")) {
                    nfse.setIssRetido("N");
                } else {
                    nfse.setIssRetido("S");
                }
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City2304285Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2304285Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (!(normalizeString(content.get(line)).startsWith(City2304285Dictionary.TOMADOR_SERVICOS))) {
                    if (normalizedContent.startsWith(City2304285Dictionary.RAZAO_SOCIAL)) {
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

            if (TextSimilarityComparator.findSimilarity(City2304285Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2304285Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (!(normalizeString(content.get(line)).startsWith(City2304285Dictionary.CODIGO_SERVICO))) {
                    if (normalizedContent.startsWith(City2304285Dictionary.RAZAO_SOCIAL)) {
                        String estabelecimentoNome = content.get(line).split(":")[1].trim();
                        estabelecimento.setNome(estabelecimentoNome);
                    }

                    // Usa regex para identificar o CNPJ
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

            if (TextSimilarityComparator.findSimilarity(City2304285Dictionary.CODIGO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City2304285Dictionary.CODIGO_SERVICO)) {
                String codigo = getCodigoServico(content.get(i + 1));
                nfse.setServico(codigo);
                nfse.setServicoLC116(codigo);
                indexVisited.add(i + 1);
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City2304285Dictionary.DESCRICAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City2304285Dictionary.DESCRICAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).startsWith(City2304285Dictionary.DESCRICAO_SERVICOS_LIMITE))) {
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

            if (normalizedContent.startsWith(City2304285Dictionary.ISS) && labelVisited.add(City2304285Dictionary.ISS)) {
                if (content.get(i + 1).contains("R$")) {
                    nfse.setValorServico(convertValueToDouble(content.get(i + 2)));
                    nfse.setValorDeducao(convertValueToDouble(content.get(i + 3)));
                    nfse.setAliqIss(convertValueToDouble(content.get(i + 6), 2));
                    nfse.setValorIss(convertValueToDouble(content.get(i + 7)));
                    continue;
                }
                nfse.setValorServico(convertValueToDouble(content.get(i + 1)));
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 2)));
                nfse.setAliqIss(convertValueToDouble(content.get(i + 5), 2));
                nfse.setValorIss(convertValueToDouble(content.get(i + 6)));
                continue;
            }

            if (normalizedContent.startsWith(City2304285Dictionary.PIS) && labelVisited.add(City2304285Dictionary.PIS)) {
                if (content.get(i + 1).contains("R$")) {
                    nfse.setValorInss(convertValueToDouble(content.get(i + 2)));
                    nfse.setValorIrrf(convertValueToDouble(content.get(i + 3)));
                    nfse.setValorCsll(convertValueToDouble(content.get(i + 4)));
                    nfse.setValorCofins(convertValueToDouble(content.get(i + 5)));
                    nfse.setValorPis(convertValueToDouble(content.get(i + 6)));
                    nfse.setValorNota(convertValueToDouble(content.get(i + 9)));
                    continue;
                }
                nfse.setValorInss(convertValueToDouble(content.get(i + 1)));
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 2)));
                nfse.setValorCsll(convertValueToDouble(content.get(i + 3)));
                nfse.setValorCofins(convertValueToDouble(content.get(i + 4)));
                nfse.setValorPis(convertValueToDouble(content.get(i + 5)));
                nfse.setValorNota(convertValueToDouble(content.get(i + 8)));
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.EUSEBIO.getCityCode(),
                        AvailableCities.EUSEBIO.getName(),
                        AvailableCities.EUSEBIO.getUf(),
                        null));
    }
}
