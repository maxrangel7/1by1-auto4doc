import boto3
import json
import urllib3

print('Loading function')

s3 = boto3.client('s3')

def lambda_handler(event, context):
    bucket = event['Records'][0]['s3']['bucket']['name']
    key = event['Records'][0]['s3']['object']['key']
    print("bucket:" + bucket)
    print("key:" + key)

    URL = "https://y2z6ip2cz7.execute-api.us-east-1.amazonaws.com/qa/auto4doc/api/document"
    data = {
               "PID": key[:-4],
               "Número da Nota": "19234890",
               "Data e Hora de Emissão": "20/04/2022 17:02:25",
               "Código de Verificação": "GDZD-MK2M",
               "CPF/CNPJ": "73.042.962/0001-87",
               "Inscrição Municipal:": "2.212.901-4",
               "Nome/Razão Social:": "THE WALT DISNEY COMPANY (BRASIL) LTDA",
               "Endereço:": "AV DAS NACOES UNIDAS 12551/12559 12551: 12.555 E 12.559",
               "AN": "BROOKLIN PAULISTA - CEP: 04578-903",
               "Município:": "São Paulo",
               "UF:SP": "",
               "Nome/Razão": "Social: JOSELITO VIANA SOARES",
               "CPF/CNPJ:": "085.675.338-64",
               "Inscrição Municipal:": "",
               "CEP:": "13140-060",
               "Município:": "Paulínia",
               "E-mail:": "",
               "CPF/CNPJ: ----": "",
               "ISS 2.90%:": "R$ 0.81",
               "PIS 1.65%:": "R$ 0.46",
               "COFINS 7.60%:": "R$ 2.12",
               "Fonte: IBPT-Instituto Brasileiro de Planejamento Tributário.": "",
               "INSS (R$)": "",
               "IRRF (R$)": "-",
               "CSLL (R$)": "-",
               "COFINS (R$)": "-",
               "PIS/PASEP (R$)": "-",
               "Código do Serviço": "02963 - Disponibilização: sem cessão definitiva: de conteúdos de vídeo por meio da internet.",
               "Base de Cálculo (R$)": "27,90",
               "Alíquota (%)": "2,90%",
               "Valor do ISS (R$)": "0,80",
               "Crédito (R$)": "0,00",
               "Município da Prestação do Serviço": "-",
               "Número Inscrição da Obra": "",
               "Valor Aproximado dos Tributos / Fonte": "-"
           }

    http = urllib3.PoolManager()
    response = http.request('POST',
                        URL,
                        body = json.dumps(data),
                        headers = {'Content-Type': 'application/json'},
                        retries = False)
    print(response.status)
    #process using S3 object
#   response = client.detect_document_text(
#         Document={'S3Object': {'Bucket': bucket, 'Name': filename}})