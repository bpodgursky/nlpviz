nlpviz
======

Source code for a sentence parse tree visualization found here: https://nlpviz.bpodgursky.com/

How it works
------------

- `www/` is the page. It draws the parse tree in the browser.
- `parser/` is the parser, a Java function on AWS Lambda. It runs Stanford CoreNLP
  on `GET /parser?text=...&lang=en` (or `lang=es`) and returns the tree as JSON.
- `deploy/` puts both behind one CloudFront address.

The function starts from a snapshot taken after the language models are loaded
(Lambda SnapStart), so visitors don't wait for them.

Building and deploying
----------------------

You need Java 17 or later, Maven and AWS credentials:

    deploy/deploy.sh [domain certificate-arn]

This builds the parser, creates or updates everything on AWS, and uploads the page.
The first build downloads about 370 MB of language models. Only the ones the page
uses are packaged, because Lambda allows at most 250 MB.
