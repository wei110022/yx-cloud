import { firstLetterLowercaseString } from "./commonUtils";

export function commonParse(element) {
  const result = {
    ...element.businessObject,
    ...element.businessObject.$attrs
  };
  return formatJsonKeyValue(result);
}

export function formatJsonKeyValue(result) {
  // 移除flowable前缀，格式化数组
  for (const key in result) {
    if (key.indexOf("flowable:") === 0) {
      const newKey = key.replace("flowable:", "");
      result[newKey] = result[key];
      delete result[key];
    }
  }
  result = documentationParse(result);
  return result;
}

export function documentationParse(obj) {
  if ("documentation" in obj) {
    let str = "";
    obj.documentation.forEach(item => {
      str += item.text;
    });
    obj.documentation = str;
  }
  return obj;
}

export function conditionExpressionParse(obj) {
  if ("conditionExpression" in obj) {
    obj.conditionExpression = obj.conditionExpression.body;
  }
  return obj;
}

export function userTaskParse(obj) {
  //转换用户任务节点中的扩展属性
  const eleV = obj.extensionElements?.values;
  for (let i = 0; i < eleV?.length; i++) {
    const value = eleV[i];
    if (value["$type"].indexOf("flowable:") === 0) {
      const newKey = firstLetterLowercaseString(value["$type"].replace("flowable:", ""));
      obj[newKey] = value.body;
    }
  }
  //转换用户任务节点中的处理人字符串为数组
  for (const key in obj) {
    if (key === "candidateUsers") {
      obj[key] = obj[key]?.split(",") || [];
    } else if (key === "candidateGroups") {
      obj[key] = obj[key]?.split(",") || [];
    }
  }
  return obj;
}
