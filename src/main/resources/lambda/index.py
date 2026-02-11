import boto3
import json
import urllib3
import urllib.parse
import time
import trp.trp2 as t2

print('Loading function')

s3 = boto3.client('s3')
textract = boto3.client('textract')
sqs = boto3.client('sqs')

def document_text_detection(bucket, document):
    job = textract.start_document_text_detection(
        DocumentLocation={
            'S3Object': {
                'Bucket': bucket,
                'Name': document
            }
        }
    )
    job_id = job['JobId']
    print('Job_id: ' + job_id)

    response = None
    status = 'IN_PROGRESS'

    delay = 2  # tempo inicial de espera em segundos

    while status == 'IN_PROGRESS':
        try:
            time.sleep(delay)
            response = textract.get_document_text_detection(JobId=job_id)
            status = response['JobStatus']

            # se ainda estiver processando, aumenta o delay (até 20s)
            if status == 'IN_PROGRESS':
                delay = min(delay * 2, 20)

        except textract.exceptions.ProvisionedThroughputExceededException as e:
            print(f"Throughput excedido. Aguardando {delay}s antes de tentar novamente.")
            time.sleep(delay)
            delay = min(delay * 2, 20)  # aumenta espera em caso de limite atingido

    detectedText = ''

    for item in response.get('Blocks', []):
        if item['BlockType'] == 'LINE':
            detectedText += item['Text'] + '\n'

    return detectedText


def analyze_expense(bucket, document):
    print(f">>> analyze_expense for {bucket}/{document}")
    response = textract.analyze_expense(
        Document={'S3Object': {'Bucket': bucket, 'Name': document}})
    return response

def analyze_document_query(bucket, document):
    print(f">>> query for {bucket}/{document}")
    #print(f"boto3 version: {boto3.__version__}")

    response = textract.start_document_analysis(
        DocumentLocation={
            'S3Object': {
                'Bucket': bucket,
                'Name': document
            }
        },
        FeatureTypes=["QUERIES"],
        QueriesConfig={
            "Queries": [
                {
                    "Text": "VALOR TOTAL DO SERVICO",
                    "Alias": "VALOR_SERVICO",
                    "Pages": ["1-1"]
                },
                {
                    "Text": "INSS",
                    "Alias": "VALOR_INSS",
                    "Pages": ["1-1"]
                },
                {
                    "Text": "IRRF",
                    "Alias": "VALOR_IRRF",
                    "Pages": ["1-1"]
                },
                {
                    "Text": "CSLL",
                    "Alias": "VALOR_CSLL",
                    "Pages": ["1-1"]
                },
                {
                    "Text": "COFINS",
                    "Alias": "VALOR_COFINS",
                    "Pages": ["1-1"]
                },
                {
                    "Text": "PIS/PASEP",
                    "Alias": "VALOR_PIS",
                    "Pages": ["1-1"]
                }
            ]
        }
    )

    job_id = response['JobId']
    response = textract.get_document_analysis(JobId=job_id)
    status = response["JobStatus"]

    while(status == "IN_PROGRESS"):
        time.sleep(3)
        response = textract.get_document_analysis(JobId=job_id)
        status = response["JobStatus"]
        #print("Job status2: {}".format(status))

    response = textract.get_document_analysis(JobId=job_id)

    return response


def lambda_handler(event, context):
    # Get the object from the event and show its content type
    bucket = event['Records'][0]['s3']['bucket']['name']
    key = urllib.parse.unquote_plus(event['Records'][0]['s3']['object']['key'], encoding='utf-8')

    result = ""

    try:
        print(">>> starting document_text_detection")
        result = document_text_detection(bucket, key)
        print(result)
        print(">>> finished document_text_detection")
        if not result:
            raise Exception("No values found for " + key);

        print(json.dumps({
            "message": f"Process finished. resultExpense = {result}",
        }))


        print(">>> starting analyze_document_query")
        resultAnalyze = analyze_document_query(bucket, key)
        #print(resultAnalyze)

        d = t2.TDocumentSchema().load(resultAnalyze)
        page = d.pages[0]

        # get_query_answers returns a list of [query, alias, answer]
        query_answers = d.get_query_answers(page=page)
        for x in query_answers:
            print(f"{key}|{x[1]}|{x[2]}")

        print(json.dumps({
            "message": f"query_answers = {query_answers}",
        }))

        print(">>> finished analyze_document_query")


        sqsResponse = sqs.send_message(
            QueueUrl="https://sqs.us-east-1.amazonaws.com/949825899466/auto4doc_textract_result",
            MessageBody=json.dumps({'content': result}),
            MessageAttributes={
                'processId': {
                    'StringValue' : key[:-4],
                    'DataType': 'String'
                }
            }
        )

        print(f"Message sent to queue: {sqsResponse}")
    except Exception as e:
        print(e)
        raise e