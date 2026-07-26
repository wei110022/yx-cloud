/**
 * 自定义 ContextPad：将快捷追加的"任务"改为"用户任务"
 * 兼容 bpmn-js 17.x
 */
class CustomContextPadProvider {
  static $inject = ['contextPad', 'modeling', 'elementFactory', 'create', 'autoPlace', 'translate'];

  private _modeling: any;
  private _elementFactory: any;
  private _create: any;
  private _autoPlace: any;
  private _translate: any;

  constructor(contextPad: any, modeling: any, elementFactory: any, create: any, autoPlace: any, translate: any) {
    this._modeling = modeling;
    this._elementFactory = elementFactory;
    this._create = create;
    this._autoPlace = autoPlace;
    this._translate = translate;
    contextPad.registerProvider(600, this);
  }

  getContextPadEntries(element: any) {
    const { _elementFactory: elementFactory, _create: create, _autoPlace: autoPlace, _translate: translate } = this;

    return function (entries: any) {
      // 替换 append.append-task：从 bpmn:Task 改为 bpmn:UserTask
      if (entries['append.append-task']) {
        const appendStart = (event: any, el: any) => {
          const shape = elementFactory.createShape({ type: 'bpmn:UserTask' });
          create.start(event, shape, { source: el });
        };

        entries['append.append-task'] = {
          group: 'model',
          className: 'bpmn-icon-user-task',
          title: translate('Append Task'),
          action: {
            dragstart: appendStart,
            click: autoPlace
              ? (event: any, el: any) => {
                  const shape = elementFactory.createShape({ type: 'bpmn:UserTask' });
                  autoPlace.append(el, shape);
                }
              : appendStart
          }
        };
      }

      return entries;
    };
  }
}

export default {
  __init__: ['customContextPadProvider'],
  customContextPadProvider: ['type', CustomContextPadProvider]
};
