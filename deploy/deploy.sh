#!/bin/sh
# Usage: deploy/deploy.sh [domain certificate-arn]
# Needs AWS credentials, Maven and Java 17 or later.
set -e
cd "$(dirname "$0")/.."
export AWS_REGION=us-east-1 AWS_PAGER=""
STACK=nlpviz-site
[ -n "$2" ] && PARAMS="--parameter-overrides Domain=$1 CertArn=$2"
mvn -q -B -f parser/pom.xml package
UPLOADS="$STACK-uploads-$(aws sts get-caller-identity --query Account --output text)"
aws s3api head-bucket --bucket "$UPLOADS" >/dev/null 2>&1 || aws s3 mb "s3://$UPLOADS"
aws cloudformation package --template-file deploy/site.yaml --s3-bucket "$UPLOADS" --output-template-file parser/target/site.yaml >/dev/null
aws cloudformation deploy --stack-name $STACK --template-file parser/target/site.yaml --no-fail-on-empty-changeset --capabilities CAPABILITY_IAM CAPABILITY_AUTO_EXPAND $PARAMS
out() { aws cloudformation describe-stacks --stack-name $STACK --output text --query "Stacks[0].Outputs[?OutputKey=='$1'].OutputValue"; }
BUCKET=$(out Bucket)
aws s3 sync www "s3://$BUCKET" --only-show-errors --delete --cache-control max-age=86400 --exclude index.html
aws s3 cp www/index.html "s3://$BUCKET/index.html" --only-show-errors --cache-control no-cache
aws cloudfront create-invalidation --distribution-id "$(out DistributionId)" --paths "/*" --query Invalidation.Status --output text
echo "https://$(out Address)"
