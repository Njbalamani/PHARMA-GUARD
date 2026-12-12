# Security Policy

## Supported versions

This is a reference implementation. Security fixes apply to the current `main` branch.

## Reporting a vulnerability

Please report security issues **privately** to the maintainer rather than opening a public issue.

- Maintainer: N J Bala Manikantan
- GitHub: https://github.com/Njbalamani

Include:

- a description of the issue and impact,
- steps to reproduce,
- affected components/versions,
- any suggested remediation.

Do not include real patient data, secrets, or exploit details in public channels.

## Scope

In scope: authentication/authorization flaws, sensitive-data exposure, injection, insecure defaults, secret leakage, and unsafe AI presentation.

Out of scope: issues requiring compromised infrastructure, social engineering, or dependencies without a practical impact path.

## Security expectations for deployments

- Set strong secrets via environment variables.
- Use TLS at the edge.
- Restrict actuator/Swagger in production.
- Apply least-privilege roles.
- Keep dependencies patched and scan images.
- Complete privacy/regulatory review before handling real data.

## Disclosure

Please allow reasonable time for investigation and remediation before public disclosure.
