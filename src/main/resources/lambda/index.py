import boto3
import json
import urllib3
import urllib.parse

print('Loading function')

s3 = boto3.client('s3')
textract = boto3.client('textract')
sqs = boto3.client('sqs')

def analyze_expense(bucket, document):
    response = textract.analyze_expense(
        Document={'S3Object': {'Bucket': bucket, 'Name': document}})
    return response


def lambda_handler(event, context):
    # Get the object from the event and show its content type
    bucket = event['Records'][0]['s3']['bucket']['name']
    key = urllib.parse.unquote_plus(event['Records'][0]['s3']['object']['key'], encoding='utf-8')

    resultExpense = ""

    try:
        print(">>> starting analyze_expense")
        resultExpense = analyze_expense(bucket, key)
        print(resultExpense)
        print(">>> finished analyze_expense")
    except Exception as e:
        print(e)

    try:
        print(json.dumps({
                "message": f"Process finished. resultExpense = {resultExpense}",
            }))
        sqs.send_message(
            QueueUrl="https://sqs.us-east-1.amazonaws.com/949825899466/auto4doc_textract_result",
            MessageBody=json.dumps(resultExpense),
            MessageAttributes={
                'processId': {
                    'StringValue' : key[:-4],
                    'DataType': 'String'
                }
            }
        )
        print(f"Message sent to queue with processId: {key[:-4]}")
    except Exception as e:
        print(e)
        print('Error getting object {} from bucket {}. Make sure they exist and your bucket is in the same region as this function.'.format(key, bucket))
        raise e