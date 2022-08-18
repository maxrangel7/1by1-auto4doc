import boto3
import json
import urllib3

print('Loading function')

s3 = boto3.client('s3')
client = boto3.client('textract')

def lambda_handler(event, context):
    bucket = event['Records'][0]['s3']['bucket']['name']
    key = event['Records'][0]['s3']['object']['key']
    print("bucket:" + bucket)
    print("key:" + key)

    pid = key[:-4]
    DOC_URL = "https://y2z6ip2cz7.execute-api.us-east-1.amazonaws.com/qa/auto4doc/api/document/" + pid
    AUTH_URL = "https://y2z6ip2cz7.execute-api.us-east-1.amazonaws.com/qa/auto4doc/api/auth/token"

    #process using S3 object
    textExtractResponse = client.detect_document_text(
        Document={'S3Object': {'Bucket': bucket, 'Name': key}})

    # Get the text blocks
    blocks=textExtractResponse['Blocks']

    # get key and value maps
    key_map = {}
    value_map = {}
    block_map = {}
    for block in blocks:
        block_id = block['Id']
        block_map[block_id] = block
        if block['BlockType'] == "KEY_VALUE_SET":
            if 'KEY' in block['EntityTypes']:
                key_map[block_id] = block
            else:
                value_map[block_id] = block

    kvs = {}
    for block_id, key_block in key_map.items():
        value_block = find_value_block(key_block, value_map)
        key = get_text(key_block, block_map)
        val = get_text(value_block, block_map)
        kvs[key] = val

    http = urllib3.PoolManager()
    authResponse = http.request('POST',
                            AUTH_URL,
                            body = json.dumps({ email: "auto4doc-interno@1by1.com.br", senha: "kPMoirIqjgRxjjEZO1K0"}),
                            headers = {'Content-Type': 'application/json'},
                            retries = False)
    authToken = authResponse.data.credencial.token
    response = http.request('POST',
                        DOC_URL,
                        body = json.dumps(kvs),
                        headers = {'Content-Type': 'application/json', 'Authorization': 'Bearer ' + token},
                        retries = False)
    print(response.status)