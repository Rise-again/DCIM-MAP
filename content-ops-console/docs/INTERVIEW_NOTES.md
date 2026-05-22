# Interview Notes

Use this file for HR-facing talking points. Keep it generic and avoid internal
product names, unreleased ideas, real phone numbers, real server addresses, and
real secrets.

## Project Summary

ContentOps Console is a general content operations admin system built with
React, TypeScript, Node.js, Express, and CSS. It demonstrates dashboard
overview, content review, report handling, user status management, and system
health monitoring.

## Highlights

- Built a React + TypeScript admin web app with a stable five-page structure.
- Designed a Mock/Real API adapter so demos stay reliable while real read-only
  health checks can be verified through the BFF.
- Used Node.js / Express as a BFF to isolate backend configuration and keep
  secrets away from the browser.
- Kept write-like actions as clearly labeled front-end simulations in the first
  version to avoid unsafe operations.

## Safe Description

基于 React + TypeScript + Node.js 开发通用内容运营管理后台，支持内容审核、
举报处理、用户状态管理和系统健康监控。通过 BFF 隔离后端配置，使用
Mock/Real 双模式兼顾演示稳定性和真实服务联调。
