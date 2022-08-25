import boto3
import io
import json
import urllib3
from pprint import pprint
from parser import (
    extract_text,
    map_word_id,
    extract_table_info,
    get_key_map,
    get_value_map,
    get_kv_map,
)

print('Loading function')

s3 = boto3.client('s3')
client = boto3.client('textract')

def lambda_handler(event, context):
    bucket = event['Records'][0]['s3']['bucket']['name']
    key = event['Records'][0]['s3']['object']['key']
    print("bucket:" + bucket)
    print("key:" + key)

    pid = key[:-4]
    print(pid)
    DOC_URL = "https://y2z6ip2cz7.execute-api.us-east-1.amazonaws.com/qa/auto4doc/api/document/" + pid
    AUTH_URL = "https://y2z6ip2cz7.execute-api.us-east-1.amazonaws.com/qa/auto4doc/api/auth/token"

    #process using S3 object
    textExtractResponse = client.analyze_expense(
        Document={'S3Object':
            {'Bucket': bucket, 'Name': key}
        }
    )

    print(json.dumps(textExtractResponse))


    # for expense_doc in textExtractResponse["ExpenseDocuments"]:
    #     for line_item_group in expense_doc["LineItemGroups"]:
    #         for line_items in line_item_group["LineItems"]:
    #             for expense_fields in line_items["LineItemExpenseFields"]:
    #                 print_labels_and_values(expense_fields)
    #                 print()

    #     print("Summary:")


    word_map = map_word_id(response)
    print(word_map)

    key_map = get_key_map(textExtractResponse, word_map)
    value_map = get_value_map(textExtractResponse, word_map)
    final_map = get_kv_map(key_map, value_map)
    print(json.dumps(final_map))

    http = urllib3.PoolManager()
    authResponse = http.request('POST',
                            AUTH_URL,
                            body = json.dumps({ 'email': 'auto4doc-interno@1by1.com.br', 'senha': 'kPMoirIqjgRxjjEZO1K0'}),
                            headers = {'Content-Type': 'application/json'},
                            retries = False)

    print(authResponse.status)
    authToken = json.loads(authResponse.data.decode('utf-8'))['credencial']['token']

    response = http.request('POST',
                        DOC_URL,
                        body = json.dumps(final_map),
                        headers = {'Content-Type': 'application/json', 'Authorization': 'Bearer ' + authToken},
                        retries = False)
    print(response.status)