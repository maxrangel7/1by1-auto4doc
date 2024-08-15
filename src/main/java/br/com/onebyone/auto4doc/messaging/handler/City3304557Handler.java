package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3304557Dictionary;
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
public class City3304557Handler implements CityHandler{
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

            if (TextSimilarityComparator.findSimilarity(City3304557Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3304557Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City3304557Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3304557Dictionary.NUMERO_NOTA)) {
                int index = i + 1;
                if (normalizeString(content.get(index)).startsWith("prefeitura")) index++;
                nfse.setNumeroNota(content.get(index));
                nfse.setCancelada("N");
                indexVisited.add(index);
            }

            if (TextSimilarityComparator.findSimilarity(City3304557Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3304557Dictionary.DATA_HORA_EMISSAO)) {
                try {
                    nfse.setDhEmissao(LocalDateTime.parse(content.get(i + 1), dateFormat));
                    indexVisited.add(i + 1);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
            }

            if (TextSimilarityComparator.findSimilarity(City3304557Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3304557Dictionary.PRESTADOR_SERVICOS)) {
                nfse.setCodigoVerificacao(content.get(i - 1));
                int numberOfLines = i + 9;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String lineContent = normalizeString(content.get(line));
                    if (lineContent.startsWith(City3304557Dictionary.CPF_CNPJ)) {
                        String prestadorId = content.get(line).split(":")[1].replaceAll("[^0-9]", "");
                        prestador.setId(prestadorId);
                        nfse.setPrestador(prestadorId);
                    } else if (lineContent.startsWith(City3304557Dictionary.RAZAO_SOCIAL)) {
                        if (lineContent.contains(":")) {
                            String prestadorName = content.get(line).split(":")[1].stripLeading();
                            prestador.setNome(prestadorName);
                            indexVisited.add(line);
                        } else {
                            String prestadorName = content.get(line).split("Nome/Razão Social")[1].stripLeading();
                            prestador.setNome(prestadorName);
                            indexVisited.add(line);
                        }

                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3304557Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3304557Dictionary.TOMADOR_SERVICOS)) {
                int numberOfLines = i + 8;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String lineContent = normalizeString(content.get(line));
                    if (lineContent.startsWith(City3304557Dictionary.CPF_CNPJ)) {
                        String estabelecimentoId = content.get(line).split(":")[1].replaceAll("[^0-9]", "");
                        estabelecimento.setId(estabelecimentoId);
                        nfse.setEstabelecimento(estabelecimentoId);
                        indexVisited.add(line);
                    } else if (lineContent.startsWith(City3304557Dictionary.RAZAO_SOCIAL)) {
                        if (lineContent.contains(":")) {
                            String estabelecimentoName = content.get(line).split(":")[1].stripLeading();
                            estabelecimento.setNome(estabelecimentoName);
                            indexVisited.add(line);
                        } else {
                            String estabelecimentoName = content.get(line).split("Nome/Razão Social")[1].stripLeading();
                            estabelecimento.setNome(estabelecimentoName);
                            indexVisited.add(line);
                        }

                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                }
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City3304557Dictionary.DESCRICAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3304557Dictionary.DESCRICAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                String lineContent = normalizeString(content.get(line));
                while (!(normalizeString(content.get(line)).startsWith(City3304557Dictionary.VALOR_TOTAL))) {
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

            if (normalizedContent.startsWith(City3304557Dictionary.VALOR_TOTAL)) {
                String valorNota = normalizedContent.split("r\\$")[1];
                nfse.setValorNota(convertValueToDouble(valorNota));
                nfse.setValorServico(convertValueToDouble(valorNota));
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3304557Dictionary.CODIGO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3304557Dictionary.CODIGO_SERVICO)) {
                String servico = content.get(i + 1).replaceAll("[^0-9.]", "");
                nfse.setServico(servico);
                nfse.setServicoLC116(servico);
                indexVisited.add(i + 1);
            }

            if (TextSimilarityComparator.findSimilarity(City3304557Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3304557Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3304557Dictionary.ALIQUOTA_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3304557Dictionary.ALIQUOTA_ISS)) {
                if (TextSimilarityComparator.findSimilarity(City3304557Dictionary.OUTRAS_INFORMACOES, normalizeString(content.get(i + 6))) > THRESHOLD_COMPARISON) continue;
                nfse.setAliqIss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3304557Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3304557Dictionary.VALOR_ISS)) {
                if (TextSimilarityComparator.findSimilarity(City3304557Dictionary.OUTRAS_INFORMACOES, normalizeString(content.get(i + 6))) > THRESHOLD_COMPARISON) continue;
                if (TextSimilarityComparator.findSimilarity(City3304557Dictionary.LEI_NFSE, normalizeString(content.get(i + 6))) > THRESHOLD_COMPARISON) continue;
                nfse.setValorIss(convertValueToDouble(content.get(i + 6)));
                indexVisited.add(i + 6);
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.RIO_DE_JANEIRO.getCityCode(),
                        AvailableCities.RIO_DE_JANEIRO.getName(),
                        AvailableCities.RIO_DE_JANEIRO.getUf(),
                        null));
    }
}
