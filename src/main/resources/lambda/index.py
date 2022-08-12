# pip install requests boto3 --target lambda/.
# zip boto3-layer.zip -r lambda/

import boto3
import requests
import json
import urllib

print('Loading function')

s3 = boto3.client('s3')

def lambda_handler(event, context):

    bucket = event['Records'][0]['s3']['bucket']['name']
    key = urllib.parse.unquote_plus(event['Records'][0]['s3']['object']['key'], encoding='utf-8')
#     response = s3.get_object(Bucket=bucket, Key=key)

    URL = "https://920a-143-255-227-72.sa.ngrok.io/auto4doc/api/document"
    data = {'file': key}

    requests.post(url = URL, json = data)
    #process using S3 object
#   response = client.detect_document_text(
#         Document={'S3Object': {'Bucket': bucket, 'Name': filename}})
